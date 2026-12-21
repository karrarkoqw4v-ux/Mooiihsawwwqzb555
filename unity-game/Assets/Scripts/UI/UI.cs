using System.Collections.Generic;
using UnityEngine;
using UnityEngine.EventSystems;
using UnityEngine.UI;

// Runtime-built UGUI: HUD, touch controls (joystick, look pad, buttons), minimap, toasts and generic menus.
public class UI : MonoBehaviour
{
    public static UI I;
    public static Font font;
    Canvas canvas;
    RectTransform root;
    Text money, clock, objective, prompt, toast, speedo, stats;
    Image healthBar, hungerBar, wantedStars;
    float toastT;
    RectTransform panel;
    Camera mapCam; RenderTexture mapRT; RawImage mapImg;

    public static Font ArabicFont()
    {
        if (font) return font;
        string[] prefer = { "NotoNaskhArabic-Regular", "Noto Naskh Arabic", "NotoSansArabic-Regular", "Noto Sans Arabic", "Roboto", "Arial", "Tahoma" };
        var installed = new HashSet<string>(Font.GetOSInstalledFontNames());
        var names = new List<string>();
        foreach (var n in prefer) if (installed.Contains(n)) names.Add(n);
        foreach (var n in installed) if (n.Contains("Arabic") && !names.Contains(n)) names.Insert(0, n);
        if (names.Count > 0) font = Font.CreateDynamicFontFromOSFont(names.ToArray(), 32);
        if (!font) font = Resources.GetBuiltinResource<Font>("LegacyRuntime.ttf");
        return font;
    }

    void Awake()
    {
        I = this;
        ArabicFont();
        var cgo = new GameObject("Canvas");
        canvas = cgo.AddComponent<Canvas>(); canvas.renderMode = RenderMode.ScreenSpaceOverlay; canvas.sortingOrder = 10;
        var sc = cgo.AddComponent<CanvasScaler>(); sc.uiScaleMode = CanvasScaler.ScaleMode.ScaleWithScreenSize; sc.referenceResolution = new Vector2(1920, 1080); sc.matchWidthOrHeight = .6f;
        cgo.AddComponent<GraphicRaycaster>();
        root = cgo.GetComponent<RectTransform>();
        if (!FindFirstObjectByType<EventSystem>()) { var es = new GameObject("EventSystem"); es.AddComponent<EventSystem>(); es.AddComponent<StandaloneInputModule>(); }

        // top-right status (RTL layout)
        var top = Box(root, new Vector2(1, 1), new Vector2(-20, -20), new Vector2(460, 170), new Color(0, 0, 0, .35f));
        money = Label(top, "", 44, new Vector2(1, 1), new Vector2(-20, -10), new Vector2(420, 56), TextAnchor.UpperRight, new Color(.55f, 1f, .55f));
        clock = Label(top, "", 28, new Vector2(1, 1), new Vector2(-20, -66), new Vector2(420, 36), TextAnchor.UpperRight, Color.white);
        healthBar = Bar(top, new Vector2(-20, -112), new Color(.9f, .25f, .25f));
        hungerBar = Bar(top, new Vector2(-20, -140), new Color(.95f, .7f, .2f));
        stats = Label(top, "", 22, new Vector2(1, 1), new Vector2(-250, -104), new Vector2(200, 60), TextAnchor.UpperRight, new Color(1, 1, 1, .8f));

        objective = Label(root, "", 30, new Vector2(.5f, 1), new Vector2(0, -24), new Vector2(1100, 50), TextAnchor.UpperCenter, new Color(1, .92f, .5f), true);
        prompt = Label(root, "", 34, new Vector2(.5f, 0), new Vector2(0, 260), new Vector2(900, 60), TextAnchor.MiddleCenter, Color.white, true);
        toast = Label(root, "", 32, new Vector2(.5f, .5f), new Vector2(0, 200), new Vector2(1100, 60), TextAnchor.MiddleCenter, Color.white, true);
        speedo = Label(root, "", 48, new Vector2(0, 0), new Vector2(360, 300), new Vector2(240, 70), TextAnchor.MiddleCenter, Color.white, true);

        BuildMinimap();
        BuildTouch();
    }

    // ---------- helpers ----------
    public static RectTransform Rect(Transform parent, string name, Vector2 anchor, Vector2 pos, Vector2 size)
    {
        var go = new GameObject(name, typeof(RectTransform));
        var rt = go.GetComponent<RectTransform>(); rt.SetParent(parent, false);
        rt.anchorMin = rt.anchorMax = anchor; rt.pivot = anchor; rt.anchoredPosition = pos; rt.sizeDelta = size;
        return rt;
    }

    public static RectTransform Box(Transform parent, Vector2 anchor, Vector2 pos, Vector2 size, Color c)
    {
        var rt = Rect(parent, "Box", anchor, pos, size);
        var im = rt.gameObject.AddComponent<Image>(); im.color = c;
        return rt;
    }

    public static Text Label(Transform parent, string s, int sizePx, Vector2 anchor, Vector2 pos, Vector2 size, TextAnchor al, Color c, bool shadow = false)
    {
        var rt = Rect(parent, "Text", anchor, pos, size);
        var t = rt.gameObject.AddComponent<Text>();
        t.font = font; t.fontSize = sizePx; t.alignment = al; t.color = c; t.text = Arabic.Fix(s);
        t.horizontalOverflow = HorizontalWrapMode.Overflow; t.verticalOverflow = VerticalWrapMode.Overflow; t.raycastTarget = false;
        if (shadow) { var sh = rt.gameObject.AddComponent<Shadow>(); sh.effectDistance = new Vector2(2, -2); sh.effectColor = new Color(0, 0, 0, .8f); }
        return t;
    }

    Image Bar(Transform parent, Vector2 pos, Color c)
    {
        var bg = Box(parent, new Vector2(1, 1), pos, new Vector2(200, 18), new Color(0, 0, 0, .5f));
        var fg = Box(bg, new Vector2(1, .5f), Vector2.zero, new Vector2(200, 18), c);
        var im = fg.GetComponent<Image>();
        return im;
    }

    public static Button Btn(Transform parent, string s, Vector2 anchor, Vector2 pos, Vector2 size, System.Action onClick, Color? col = null, int fs = 30)
    {
        var rt = Box(parent, anchor, pos, size, col ?? new Color(.12f, .16f, .26f, .85f));
        var b = rt.gameObject.AddComponent<Button>();
        b.onClick.AddListener(() => { Sfx.Play(Sfx.Coin(), Camera.main ? Camera.main.transform.position : Vector3.zero, .15f, 0); onClick(); });
        var t = Label(rt, s, fs, new Vector2(.5f, .5f), Vector2.zero, size, TextAnchor.MiddleCenter, Color.white);
        return b;
    }

    public void Toast(string shaped, float time = 3f) { toast.text = shaped; toastT = time; }
    public void Say(string raw, float time = 3f) => Toast(Arabic.Fix(raw), time);
    public void Objective(string raw) { objective.text = Arabic.Fix(raw); }
    public void Prompt(string raw) { prompt.text = string.IsNullOrEmpty(raw) ? "" : Arabic.Fix(raw); }

    // ---------- minimap ----------
    void BuildMinimap()
    {
        mapRT = new RenderTexture(256, 256, 16);
        var go = new GameObject("MapCam"); mapCam = go.AddComponent<Camera>();
        mapCam.orthographic = true; mapCam.orthographicSize = 90; mapCam.targetTexture = mapRT;
        mapCam.clearFlags = CameraClearFlags.SolidColor; mapCam.backgroundColor = new Color(.15f, .15f, .15f);
        mapCam.transform.rotation = Quaternion.Euler(90, 0, 0);
        mapCam.enabled = false;
        var frame = Box(root, new Vector2(0, 1), new Vector2(20, -20), new Vector2(300, 300), new Color(0, 0, 0, .6f));
        mapImg = Rect(frame, "Map", new Vector2(.5f, .5f), Vector2.zero, new Vector2(290, 290)).gameObject.AddComponent<RawImage>();
        mapImg.texture = mapRT;
        var dot = Box(frame, new Vector2(.5f, .5f), Vector2.zero, new Vector2(14, 14), new Color(.2f, .6f, 1f));
        markerDot = Box(frame, new Vector2(.5f, .5f), Vector2.zero, new Vector2(16, 16), new Color(1, .85f, .1f));
    }
    RectTransform markerDot;
    int mapFrame;

    // ---------- touch controls ----------
    RectTransform joyBase, joyKnob; int joyFinger = -1, lookFinger = -1; Vector2 lookLast;
    public bool touchUI;

    void BuildTouch()
    {
        touchUI = Input.touchSupported || Application.isMobilePlatform;
        if (!touchUI) return;
        joyBase = Box(root, new Vector2(0, 0), new Vector2(60, 60), new Vector2(280, 280), new Color(1, 1, 1, .12f));
        joyKnob = Box(joyBase, new Vector2(.5f, .5f), Vector2.zero, new Vector2(120, 120), new Color(1, 1, 1, .35f));
        joyBase.GetComponent<Image>().raycastTarget = false; joyKnob.GetComponent<Image>().raycastTarget = false;
        string[] labels = { "تفاعل", "سيارة", "قائمة", "زمور" }; string[] acts = { "interact", "vehicle", "menu", "horn" };
        for (int i = 0; i < 4; i++)
        {
            string a = acts[i];
            Btn(root, labels[i], new Vector2(1, 0), new Vector2(-40 - (i % 2) * 170, 220 + (i / 2) * 150), new Vector2(150, 130), () => Inp.Press(a), new Color(.1f, .14f, .25f, .7f), 28);
        }
        holdJump = HoldBtn("قفز/فرامل", new Vector2(-40, 60));
        holdSprint = HoldBtn("ركض", new Vector2(-210, 60));
    }

    RectTransform holdJump, holdSprint;
    RectTransform HoldBtn(string s, Vector2 pos)
    {
        var b = Box(root, new Vector2(1, 0), pos, new Vector2(150, 130), new Color(.25f, .1f, .1f, .7f));
        Label(b, s, 26, new Vector2(.5f, .5f), Vector2.zero, new Vector2(150, 130), TextAnchor.MiddleCenter, Color.white);
        return b;
    }

    bool Inside(RectTransform r, Vector2 screen) => RectTransformUtility.RectangleContainsScreenPoint(r, screen, null);

    void UpdateTouch()
    {
        if (!touchUI) return;
        Inp.TouchSprint = false; Inp.TouchJump = false;
        bool joySeen = false, lookSeen = false;
        for (int i = 0; i < Input.touchCount; i++)
        {
            var t = Input.GetTouch(i);
            if (Inside(holdJump, t.position)) { Inp.TouchJump = true; continue; }
            if (Inside(holdSprint, t.position)) { Inp.TouchSprint = true; continue; }
            if (t.phase == TouchPhase.Began)
            {
                if (EventSystem.current && EventSystem.current.IsPointerOverGameObject(t.fingerId)) continue;
                if (t.position.x < Screen.width * .4f && joyFinger < 0) joyFinger = t.fingerId;
                else if (lookFinger < 0) { lookFinger = t.fingerId; lookLast = t.position; }
            }
            if (t.fingerId == joyFinger)
            {
                joySeen = true;
                Vector2 c = RectTransformUtility.WorldToScreenPoint(null, joyBase.position);
                float rad = joyBase.rect.width * joyBase.lossyScale.x * .5f;
                Vector2 d = (t.position - c) / rad; if (d.magnitude > 1) d.Normalize();
                Inp.TouchMove = d; joyKnob.anchoredPosition = d * 90;
                if (t.phase == TouchPhase.Ended || t.phase == TouchPhase.Canceled) joyFinger = -1;
            }
            else if (t.fingerId == lookFinger)
            {
                lookSeen = true;
                Vector2 delta = t.position - lookLast; lookLast = t.position;
                Inp.TouchLook += new Vector2(delta.x, -delta.y) * 0.18f;
                if (t.phase == TouchPhase.Ended || t.phase == TouchPhase.Canceled) lookFinger = -1;
            }
        }
        if (!joySeen) { joyFinger = -1; Inp.TouchMove = Vector2.zero; joyKnob.anchoredPosition = Vector2.zero; }
        if (!lookSeen) lookFinger = -1;
    }

    // ---------- panels ----------
    public RectTransform OpenPanel(string title, float w = 1100, float h = 760)
    {
        if (panel) Destroy(panel.gameObject);
        panel = null;
        Inp.UiOpen = true;
        panel = Box(root, new Vector2(.5f, .5f), Vector2.zero, new Vector2(w, h), new Color(.05f, .07f, .12f, .94f));
        Label(panel, title, 42, new Vector2(.5f, 1), new Vector2(0, -20), new Vector2(w, 60), TextAnchor.UpperCenter, new Color(1, .85f, .4f));
        Btn(panel, "✕", new Vector2(0, 1), new Vector2(16, -16), new Vector2(80, 70), ClosePanel, new Color(.5f, .12f, .12f, .9f), 36);
        return panel;
    }

    public void ClosePanel()
    {
        if (panel) Destroy(panel.gameObject);
        panel = null; Inp.UiOpen = false;
        if (Game.I) Game.I.OnPanelClosed();
    }

    public bool PanelOpen => panel;

    // vertical list of buttons inside panel (RTL text)
    public void List(RectTransform p, IList<(string label, System.Action act)> items, int columns = 2, float top = 110)
    {
        float w = p.rect.width, colW = (w - 60) / columns;
        for (int i = 0; i < items.Count; i++)
        {
            int c = columns - 1 - (i % columns), r = i / columns;
            var it = items[i];
            Btn(p, it.label, new Vector2(0, 1), new Vector2(30 + c * colW, -top - r * 96), new Vector2(colW - 16, 84), it.act, null, 28);
        }
    }

    // ---------- per-frame ----------
    void Update()
    {
        Inp.Poll();
        UpdateTouch();
        var g = Game.I; var pl = Player.I;
        if (g && pl)
        {
            money.text = Arabic.Fix($"{Economy.I.money:N0} د.ع");
            clock.text = Arabic.Fix($"{Sky.I.Clock}  ·  {Sky.I.WeatherName}  ·  {Sky.I.Season}  ·  اليوم {Sky.I.day}");
            healthBar.rectTransform.sizeDelta = new Vector2(200 * pl.health / 100f, 18);
            hungerBar.rectTransform.sizeDelta = new Vector2(200 * pl.hunger / 100f, 18);
            stats.text = Arabic.Fix(g.wanted > 0 ? "مطلوب " + new string('★', g.wanted) : "");
            if (pl.car) speedo.text = Arabic.Fix($"{Mathf.RoundToInt(pl.car.Speed * 3.6f)} كم/س" + (pl.car.health < 40 ? "  ⚠" : "")); else speedo.text = "";
            if (++mapFrame % 4 == 0)
            {
                mapCam.transform.position = pl.Position + Vector3.up * 200;
                mapCam.Render();
                var mt = Missions.I ? Missions.I.MarkerPos : (Vector3?)null;
                if (mt.HasValue)
                {
                    Vector3 d = mt.Value - pl.Position; Vector2 m = new Vector2(d.x, d.z) / mapCam.orthographicSize * 145;
                    if (m.magnitude > 140) m = m.normalized * 140;
                    markerDot.anchoredPosition = m; markerDot.gameObject.SetActive(true);
                }
                else markerDot.gameObject.SetActive(false);
            }
        }
        if (toastT > 0) { toastT -= Time.deltaTime; if (toastT <= 0) toast.text = ""; }
    }
}
