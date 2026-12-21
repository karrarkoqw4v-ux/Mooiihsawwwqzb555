using System.Collections.Generic;
using UnityEngine;

// Story missions with side characters, jobs (taxi / delivery), races and random street events.
public class Missions : MonoBehaviour
{
    public static Missions I;
    public int storyStep;
    GameObject beacon;
    Vector3? marker;
    public Vector3? MarkerPos => marker;
    System.Action onArrive;
    float arriveRadius = 5;
    bool needCar;
    float timer = -1;
    string objText = "";
    Pedestrian passenger;
    List<Vector3> checkpoints;
    int cpIndex;
    Human storyNpc;

    void Awake()
    {
        I = this;
        beacon = MeshKit.Obj("Beacon", MeshKit.Cylinder(1.2f, 60, 16), Mats.Emissive(new Color(1, .8f, .1f), new Color(3, 2.2f, .3f), null, null, "beacon"), null, Vector3.zero, false);
        beacon.SetActive(false);
    }

    void SetMarker(Vector3? p, string obj, System.Action arrive, bool car = false, float radius = 5)
    {
        marker = p; onArrive = arrive; needCar = car; arriveRadius = radius; objText = obj;
        beacon.SetActive(p.HasValue);
        if (p.HasValue) beacon.transform.position = p.Value + Vector3.up * 30;
        UI.I.Objective(obj);
    }

    public void Cancel()
    {
        SetMarker(null, "", null); timer = -1; checkpoints = null;
        if (passenger) { passenger.isPassenger = false; passenger.gameObject.SetActive(true); passenger.Relocate(Pedestrians.RandomSidewalk(Player.I.Position, 20)); passenger = null; }
    }

    void Update()
    {
        if (!Player.I) return;
        if (timer > 0)
        {
            timer -= Time.deltaTime;
            UI.I.Objective(objText + $"  ⏱ {Mathf.CeilToInt(timer)}");
            if (timer <= 0) { UI.I.Say("انتهى الوقت! فشلت المهمة"); Cancel(); if (Economy.I.job != "") Invoke(nameof(StartJob), 3); return; }
        }
        if (marker.HasValue)
        {
            beacon.transform.localScale = new Vector3(1 + Mathf.Sin(Time.time * 4) * .1f, 1, 1 + Mathf.Sin(Time.time * 4) * .1f);
            Vector3 pp = Player.I.Position;
            float d = Vector2.Distance(new Vector2(pp.x, pp.z), new Vector2(marker.Value.x, marker.Value.z));
            if (d < arriveRadius && (!needCar || (Player.I.car && Player.I.car.Speed < 4)))
            {
                var a = onArrive; onArrive = null; a?.Invoke();
            }
        }
    }

    // ---------------- jobs ----------------
    public void StartJob()
    {
        if (Economy.I.job == "taxi") TaxiPickup();
        else if (Economy.I.job == "delivery") DeliveryPickup();
    }

    void TaxiPickup()
    {
        var p = Pedestrians.I.NearestToPlayer(200);
        if (!p) { Invoke(nameof(TaxiPickup), 3); return; }
        p.act = Activity.Idle;
        SetMarker(p.transform.position, "تكسي: روح للزبون واوقف يمه", () =>
        {
            passenger = p; p.isPassenger = true; p.gameObject.SetActive(false);
            var dest = City.I.shopDoors[Random.Range(0, City.I.shopDoors.Count)].door;
            float dist = Vector3.Distance(dest, Player.I.Position);
            timer = 30 + dist / 9f;
            SetMarker(dest, "وصّل الزبون للمكان المحدد", () =>
            {
                timer = -1;
                int pay = 2000 + Mathf.RoundToInt(dist * 12);
                Economy.I.Earn(pay, "أجرة تكسي");
                passenger.isPassenger = false; passenger.gameObject.SetActive(true); passenger.Relocate(dest + Vector3.right * 2); passenger.body.expression = Expression.Happy;
                passenger = null;
                Economy.I.jobXp++;
                Invoke(nameof(StartJob), 2);
            }, true, 7);
            UI.I.Say("الزبون: «الله يخليك، بسرعة شوية!»");
        }, true, 7);
    }

    void DeliveryPickup()
    {
        Vector3 rest = Vector3.zero; float bd = 1e9f;
        foreach (var s in City.I.shopDoors) if (s.kind == ShopKind.Food) { float d = Vector3.Distance(s.door, Player.I.Position); if (d < bd) { bd = d; rest = s.door; } }
        SetMarker(rest, "استلم الطلب من المطعم", () =>
        {
            var h = City.I.houses[Random.Range(0, City.I.houses.Count)];
            float dist = Vector3.Distance(h.entrance, Player.I.Position);
            timer = 25 + dist / 8f;
            SetMarker(h.entrance, "وصّل الطلب للبيت", () =>
            {
                timer = -1;
                Economy.I.Earn(1500 + Mathf.RoundToInt(dist * 8), "توصيل طلب");
                Invoke(nameof(StartJob), 2);
            }, false, 4);
        }, false, 4);
    }

    // ---------------- story ----------------
    static readonly string[] StoryNames = { "أبو علي", "أم زينب", "سيف" };

    public void SpawnStoryGiver()
    {
        if (storyStep >= StoryNames.Length) return;
        if (storyNpc) Destroy(storyNpc.gameObject);
        var h = new GameObject("Story_" + storyStep).AddComponent<Human>();
        var l = new HumanLook(); l.Randomize(new System.Random(500 + storyStep));
        if (storyStep == 0) { l.female = false; l.hair = 5; l.beard = 2; l.outfit = 2; l.shirt = new Color(.85f, .82f, .75f); l.hairColor = new Color(.5f, .5f, .5f); }
        if (storyStep == 1) { l.female = true; l.hair = 6; l.outfit = 4; l.shirt = new Color(.05f, .05f, .06f); }
        if (storyStep == 2) { l.female = false; l.hair = 2; l.outfit = 1; l.shirt = new Color(.8f, .1f, .1f); }
        h.Build(l);
        Vector3 p = Player.I.Position + Player.I.transform.forward * 6; p.y = City.CURB;
        var near = Pedestrians.RandomSidewalk(Player.I.Position, 30);
        h.transform.position = storyStep == 0 ? p : near;
        h.lookTarget = Player.I.transform;
        h.expression = storyStep == 1 ? Expression.Sad : Expression.Happy;
        storyNpc = h;
        var col = h.gameObject.AddComponent<CapsuleCollider>(); col.height = 1.7f; col.center = Vector3.up * .85f; col.radius = .3f;
        // "!" marker
        var ex = MeshKit.Obj("Mark", MeshKit.Ellipsoid(.15f, .35f, .15f), Mats.Emissive(new Color(1, .8f, 0), new Color(3, 2, 0), null, null, "excl"), h.transform, new Vector3(0, 2.4f, 0), false);
        City.I.interactables.Add(new Interactable { pos = h.transform.position, radius = 3, label = "تكلّم", owner = h.gameObject, action = TalkStory });
        UI.I.Objective("في شخص يريدك: " + StoryNames[storyStep] + " (العلامة الصفراء)");
        SetMarkerOnly(h.transform.position);
    }

    void SetMarkerOnly(Vector3 p) { marker = p; beacon.SetActive(true); beacon.transform.position = p + Vector3.up * 30; onArrive = null; }

    public void StartStory() { if (!storyNpc) SpawnStoryGiver(); else UI.I.Say("روح لـ " + StoryNames[Mathf.Min(storyStep, 2)]); }

    void TalkStory()
    {
        if (!storyNpc) return;
        storyNpc.talking = true;
        string who = StoryNames[storyStep];
        string line; System.Action go;
        switch (storyStep)
        {
            case 0:
                line = "هلو ابني! آني أبو علي. أريدك توصل هالأمانة لأخوي حجي كاظم بمعرض سيارات دجلة. وأجرك محفوظ!";
                go = () => SetMarker(City.I.dealerSpot, "وصّل الأمانة لحجي كاظم (معرض دجلة)", () => { Economy.I.Earn(10000, "أمانة أبو علي"); NextStory(); });
                break;
            case 1:
                line = "الله يخليك ابني، بنتي زينب تعبانة وأريد أوصل للمستشفى بسرعة!";
                go = () =>
                {
                    Vector3 hosp = City.Node(City.NB - 1, City.NB - 1) + new Vector3(10, 0, 10);
                    timer = 120;
                    SetMarker(storyNpc.transform.position, "اركب سيارة وخذ أم زينب", () =>
                    {
                        storyNpc.gameObject.SetActive(false);
                        SetMarker(hosp, "وصّل أم زينب للمستشفى", () => { timer = -1; Economy.I.Earn(15000, "إنقاذ زينب"); storyNpc.gameObject.SetActive(true); storyNpc.transform.position = hosp + Vector3.right * 3; NextStory(); }, true, 8);
                    }, true, 8);
                };
                break;
            default:
                line = "إذا انت سايق صدك، تعال نتسابق! ثلاث نقاط وبوقت محدد. الفايز ياخذ 25 ألف!";
                go = () => StartRace(25000);
                break;
        }
        var p = UI.I.OpenPanel(Arabic.Fix(who), 1200, 480);
        UI.Label(p, WrapAr(line, 48), 32, new Vector2(.5f, 1), new Vector2(0, -110), new Vector2(1100, 220), TextAnchor.UpperCenter, Color.white);
        UI.Btn(p, "تمام، يلا", new Vector2(.5f, 0), new Vector2(0, 30), new Vector2(360, 90), () => { UI.I.ClosePanel(); storyNpc.talking = false; go(); });
    }

    // UGUI wraps lines in visual order; we wrap logically before shaping.
    public static string WrapAr(string s, int max)
    {
        var words = s.Split(' '); var lines = new List<string>(); string cur = "";
        foreach (var w in words) { if ((cur + " " + w).Length > max && cur.Length > 0) { lines.Add(cur); cur = w; } else cur = cur.Length == 0 ? w : cur + " " + w; }
        if (cur.Length > 0) lines.Add(cur);
        return string.Join("\n", lines);
    }

    void NextStory()
    {
        storyStep++;
        if (storyNpc) { storyNpc.expression = Expression.Happy; var m = storyNpc.transform.Find("Mark"); if (m) Destroy(m.gameObject); }
        City.I.interactables.RemoveAll(i => i.owner == (storyNpc ? storyNpc.gameObject : null));
        storyNpc = null;
        Game.I.Save();
        if (storyStep < StoryNames.Length) Invoke(nameof(SpawnStoryGiver), 8);
        else UI.I.Say("خلّصت القصة! استمر بالوظائف واشتري بيوت وسيارات");
    }

    public void StartRace(int prize)
    {
        checkpoints = new List<Vector3>();
        var n = City.NearestNode(Player.I.Position);
        Vector2Int[] steps = { new Vector2Int(2, 0), new Vector2Int(0, 2), new Vector2Int(-2, 0) };
        foreach (var s in steps) { n += s; n.x = Mathf.Clamp(n.x, 0, City.NB); n.y = Mathf.Clamp(n.y, 0, City.NB); checkpoints.Add(City.Node(n.x, n.y)); }
        cpIndex = 0; timer = 75;
        NextCheckpoint(prize);
    }

    void NextCheckpoint(int prize)
    {
        if (cpIndex >= checkpoints.Count) { timer = -1; Economy.I.Earn(prize, "فزت بالسباق!"); checkpoints = null; if (storyStep == 2) NextStory(); else SetMarker(null, "", null); return; }
        SetMarker(checkpoints[cpIndex], $"سباق: نقطة {cpIndex + 1} من {checkpoints.Count}", () => { cpIndex++; timer += 10; NextCheckpoint(prize); }, false, 9);
    }
}
