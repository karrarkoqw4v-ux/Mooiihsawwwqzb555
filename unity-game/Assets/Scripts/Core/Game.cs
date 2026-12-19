using System.Collections.Generic;
using UnityEngine;
using UnityEngine.Rendering;
using UnityEngine.Rendering.Universal;

[System.Serializable]
public class SaveData
{
    public int money; public HumanLook look; public float hour; public int day; public int story;
    public List<int> houses = new List<int>(); public int home = -1; public string job = "";
    public int carSpec = -1; public Color carColor; public Vector3 pos;
}

// Bootstraps the whole game from an empty scene: world, sky, people, traffic, UI, missions, save/load.
public class Game : MonoBehaviour
{
    public static Game I;
    public HumanLook look;
    public int wanted; float wantedT;
    public readonly List<(Vector3 pos, Quaternion rot, HumanLook look, Transform parent)> pendingKeepers = new List<(Vector3, Quaternion, HumanLook, Transform)>();
    public Vector3 dealerDisplay;
    const string SaveKey = "baghdad_unity_save_v1";
    bool started;
    Volume volume;
    Bloom bloom;
    float fpsAvg = 60, qualityT = 5;
    bool creatorFocus;

    [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
    static void Boot()
    {
        if (I) return;
        new GameObject("Game").AddComponent<Game>();
    }

    void Awake()
    {
        I = this;
        Application.targetFrameRate = 60;
        Screen.sleepTimeout = SleepTimeout.NeverSleep;
        QualitySettings.shadowDistance = 70;

        // remove any default camera/light the scene might contain
        foreach (var c in FindObjectsByType<Camera>(FindObjectsSortMode.None)) if (c.gameObject != gameObject) Destroy(c.gameObject);
        foreach (var l in FindObjectsByType<Light>(FindObjectsSortMode.None)) Destroy(l.gameObject);

        gameObject.AddComponent<Economy>();
        gameObject.AddComponent<Shops>();
        new GameObject("UI").AddComponent<UI>();
        new GameObject("Sky").AddComponent<Sky>();
        new GameObject("City").AddComponent<City>();
        new GameObject("Traffic").AddComponent<Traffic>();
        new GameObject("Pedestrians").AddComponent<Pedestrians>();

        var camGo = new GameObject("MainCamera"); camGo.tag = "MainCamera";
        var cam = camGo.AddComponent<Camera>();
        camGo.AddComponent<AudioListener>();
        camGo.AddComponent<CamRig>();
        var data = cam.GetUniversalAdditionalCameraData();
        data.renderPostProcessing = true;
        data.antialiasing = AntialiasingMode.FastApproximateAntialiasing;
        SetupPostFx();

        var pgo = new GameObject("Player");
        pgo.AddComponent<Player>();
        gameObject.AddComponent<Missions>();

        var music = gameObject.AddComponent<AudioSource>();
        music.clip = Sfx.Music(); music.loop = true; music.volume = .25f; music.Play();
    }

    void SetupPostFx()
    {
        var go = new GameObject("PostFX");
        volume = go.AddComponent<Volume>(); volume.isGlobal = true;
        var prof = ScriptableObject.CreateInstance<VolumeProfile>();
        bloom = prof.Add<Bloom>(true); bloom.intensity.Override(.6f); bloom.threshold.Override(1.0f); bloom.scatter.Override(.65f);
        var tm = prof.Add<Tonemapping>(true); tm.mode.Override(TonemappingMode.ACES);
        var ca = prof.Add<ColorAdjustments>(true); ca.postExposure.Override(.25f); ca.contrast.Override(8); ca.saturation.Override(6);
        var vg = prof.Add<Vignette>(true); vg.intensity.Override(.22f);
        volume.profile = prof;
    }

    void Start()
    {
        // spawn shop keepers (queued by City while building)
        foreach (var k in pendingKeepers)
        {
            var h = new GameObject("Shopkeeper").AddComponent<Human>();
            h.Build(k.look);
            h.transform.SetParent(k.parent, true);
            h.transform.SetPositionAndRotation(k.pos, k.rot * Quaternion.Euler(0, 180, 0) * Quaternion.Euler(0, 180, 0));
            h.expression = Expression.Happy;
            var col = h.gameObject.AddComponent<CapsuleCollider>(); col.height = 1.7f; col.center = Vector3.up * .85f; col.radius = .3f;
        }
        // keepers face the door (+z of shop root): pendingKeepers rotation is shop rotation already
        ShowMenu();
    }

    void ShowMenu()
    {
        Inp.UiOpen = true;
        Player.I.transform.position = new Vector3(City.Line(3) + City.ROAD / 2 + 2, City.CURB + .1f, City.Line(3) + 30);
        bool hasSave = PlayerPrefs.HasKey(SaveKey);
        var p = UI.I.OpenPanel(Arabic.Fix("مدينة بغداد"), 1000, 640);
        UI.Label(p, "لعبة عالم مفتوح · Unity 6", 30, new Vector2(.5f, 1), new Vector2(0, -90), new Vector2(900, 50), TextAnchor.UpperCenter, new Color(.8f, .85f, 1));
        float y = -190;
        if (hasSave) { UI.Btn(p, "متابعة اللعب", new Vector2(.5f, 1), new Vector2(0, y), new Vector2(520, 96), () => Begin(true), new Color(.15f, .45f, .25f, .95f), 36); y -= 120; }
        UI.Btn(p, "لعبة جديدة", new Vector2(.5f, 1), new Vector2(0, y), new Vector2(520, 96), () => Begin(false), null, 36); y -= 120;
        UI.Label(p, "التحكم: عصا الحركة يسار · اسحب يمين للنظر · أزرار للتفاعل والسيارة\nكمبيوتر: WASD · Shift ركض · Space قفز · E تفاعل · F سيارة · Tab قائمة", 24, new Vector2(.5f, 0), new Vector2(0, 30), new Vector2(950, 90), TextAnchor.LowerCenter, new Color(1, 1, 1, .7f));
        Player.I.SetLook(new HumanLook());
        CamRig.I.target = Player.I.transform;
    }

    void Begin(bool load)
    {
        UI.I.ClosePanel();
        look = new HumanLook();
        Vector3 start = new Vector3(City.Line(3) + City.ROAD / 2 + 2, City.CURB + .1f, City.Line(3) + 30);
        if (load && Load(out var s))
        {
            look = s.look ?? look; Economy.I.money = s.money; Sky.I.hour = s.hour; Sky.I.day = s.day; Missions.I.storyStep = s.story;
            Economy.I.houses = s.houses ?? new List<int>(); Economy.I.homeId = s.home; Economy.I.job = s.job ?? "";
            if (s.pos != Vector3.zero) start = s.pos + Vector3.up * .2f;
            if (s.carSpec >= 0)
            {
                var c = Car.Spawn(s.carSpec, s.carColor, start + new Vector3(-6, 0, 0), Quaternion.identity);
                c.owned = true; Player.I.ownedCar = c; Traffic.I.Register(c);
            }
        }
        else PlayerPrefs.DeleteKey(SaveKey);
        Player.I.cc.enabled = false; Player.I.transform.position = start; Player.I.cc.enabled = true;
        Player.I.SetLook(look);
        CamRig.I.target = Player.I.transform;
        Sky.I.SetWeather(Weather.Clear);
        Traffic.I.SpawnAll(start);
        Pedestrians.I.SpawnAll(start);
        started = true;
        if (!load || Missions.I.storyStep == 0) Creator.Open(false);
        else Missions.I.SpawnStoryGiver();
        if (Economy.I.job != "") Missions.I.StartJob();
    }

    public void OnPanelClosed()
    {
        if (creatorFocus) { creatorFocus = false; CamRig.I.dist = 4.2f; CamRig.I.pitch = 12; if (look != null) Player.I.SetLook(look); }
        if (started && Missions.I && Missions.I.storyStep == 0 && !Missions.I.MarkerPos.HasValue) Missions.I.SpawnStoryGiver();
    }

    public void FocusCreator(bool on)
    {
        creatorFocus = on;
        if (on) { CamRig.I.dist = 1.6f; CamRig.I.pitch = 4; CamRig.I.yaw = Player.I.transform.eulerAngles.y + 160; }
    }

    public void Wanted(int add) { wanted = Mathf.Clamp(wanted + add, 0, 5); wantedT = 40; }

    public void Respawn()
    {
        UI.I.Say("انصبت! تم نقلك للمستشفى ودفعت 2,000");
        Economy.I.money = Mathf.Max(0, Economy.I.money - 2000);
        if (Player.I.car) Player.I.ExitCar();
        Player.I.health = 100; Player.I.hunger = 60;
        Vector3 p = City.Node(City.NB - 1, City.NB - 1) + new Vector3(10, City.CURB + .2f, 10);
        if (Economy.I.homeId >= 0) { var h = City.I.houses.Find(x => x.id == Economy.I.homeId); if (h != null) p = h.entrance; }
        Player.I.cc.enabled = false; Player.I.transform.position = p; Player.I.cc.enabled = true;
    }

    public void Save()
    {
        var s = new SaveData
        {
            money = Economy.I.money, look = look, hour = Sky.I.hour, day = Sky.I.day, story = Missions.I.storyStep,
            houses = Economy.I.houses, home = Economy.I.homeId, job = Economy.I.job, pos = Player.I.car ? Player.I.car.transform.position : Player.I.transform.position
        };
        if (Player.I.ownedCar) { s.carSpec = Player.I.ownedCar.specIndex; s.carColor = Player.I.ownedCar.color; }
        PlayerPrefs.SetString(SaveKey, JsonUtility.ToJson(s)); PlayerPrefs.Save();
    }

    bool Load(out SaveData s)
    {
        s = null;
        if (!PlayerPrefs.HasKey(SaveKey)) return false;
        try { s = JsonUtility.FromJson<SaveData>(PlayerPrefs.GetString(SaveKey)); return s != null; } catch { return false; }
    }

    float autosave = 60;
    void Update()
    {
        if (!started) return;
        // interaction prompts
        Interactable best = null; float bd = 99;
        Vector3 pp = Player.I.Position;
        if (!Player.I.car && !UI.I.PanelOpen)
            foreach (var it in City.I.interactables)
            {
                if (it.owner && !it.owner.activeInHierarchy) continue;
                Vector3 ip = it.owner && it.owner.GetComponent<Human>() ? it.owner.transform.position : it.pos;
                float d = Vector3.Distance(ip, pp);
                if (d < it.radius && d < bd) { bd = d; best = it; }
            }
        if (UI.I.PanelOpen) UI.I.Prompt("");
        else if (best != null) UI.I.Prompt("E / تفاعل: " + best.label);
        else if (Player.I.car) UI.I.Prompt(Player.I.car.Speed < 6 ? "F / سيارة: نزول" : "");
        else { var c = Player.I.NearestCar(4.5f); UI.I.Prompt(c ? "F / سيارة: اركب " + c.spec.name : ""); }
        if (Inp.Interact && best != null) best.action();
        if (Inp.Menu) { if (UI.I.PanelOpen) UI.I.ClosePanel(); else OpenMenu(); }

        if (wanted > 0) { wantedT -= Time.deltaTime; if (wantedT < 0) { wanted--; wantedT = 30; } }
        autosave -= Time.deltaTime; if (autosave < 0) { autosave = 60; Save(); }

        // adaptive quality for phones
        fpsAvg = Mathf.Lerp(fpsAvg, 1f / Mathf.Max(Time.unscaledDeltaTime, .001f), .05f);
        qualityT -= Time.unscaledDeltaTime;
        if (qualityT < 0)
        {
            qualityT = 4;
            var urp = GraphicsSettings.currentRenderPipeline as UniversalRenderPipelineAsset;
            if (urp)
            {
                if (fpsAvg < 26 && urp.renderScale > .6f) { urp.renderScale -= .1f; if (urp.renderScale < .75f) bloom.active = false; }
                else if (fpsAvg > 50 && urp.renderScale < 1f) urp.renderScale += .05f;
            }
        }
    }

    void OpenMenu()
    {
        var p = UI.I.OpenPanel(Arabic.Fix("القائمة"), 900, 760);
        var items = new List<(string, System.Action)>
        {
            (Arabic.Fix("تعديل الشخصية"), () => Creator.Open(false)),
            (Arabic.Fix("مهمة القصة"), () => { UI.I.ClosePanel(); Missions.I.StartStory(); }),
            (Arabic.Fix("تغيير الطقس"), () => { Sky.I.SetWeather((Weather)(((int)Sky.I.weather + 1) % 5)); UI.I.Say("الطقس: " + Sky.I.WeatherName); }),
            (Arabic.Fix("تقديم الوقت 3 ساعات"), () => { Sky.I.hour = (Sky.I.hour + 3) % 24; }),
            (Arabic.Fix("نادي سيارتي"), () => CallCar()),
            (Arabic.Fix("حفظ اللعبة"), () => { Save(); UI.I.Say("تم الحفظ"); }),
            (Arabic.Fix("إلغاء المهمة"), () => { Missions.I.Cancel(); UI.I.ClosePanel(); }),
            (Arabic.Fix("الجودة: " + (QualitySettings.shadowDistance > 40 ? "عالية" : "واطية")), () => { QualitySettings.shadowDistance = QualitySettings.shadowDistance > 40 ? 25 : 70; bloom.active = QualitySettings.shadowDistance > 40; UI.I.ClosePanel(); }),
        };
        UI.I.List(p, items, 2);
    }

    void CallCar()
    {
        UI.I.ClosePanel();
        var c = Player.I.ownedCar;
        if (!c) { UI.I.Say("ما عندك سيارة. اشتري وحدة من معرض دجلة"); return; }
        Vector3 p = Player.I.transform.position;
        var n = City.NearestNode(p);
        Vector3 road = City.Node(n.x, n.y);
        Vector3 dir = Mathf.Abs(p.x - road.x) > Mathf.Abs(p.z - road.z) ? Vector3.right : Vector3.forward;
        Vector3 spot = road + dir * Vector3.Dot(p - road, dir); spot.y = .3f;
        c.rb.linearVelocity = Vector3.zero; c.rb.angularVelocity = Vector3.zero;
        c.transform.SetPositionAndRotation(spot + Vector3.Cross(Vector3.up, dir) * 3.4f, Quaternion.LookRotation(dir));
        UI.I.Say("سيارتك وصلت!");
    }
}
