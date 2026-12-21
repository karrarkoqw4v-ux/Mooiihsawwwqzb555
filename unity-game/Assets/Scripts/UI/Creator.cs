using UnityEngine;
using UnityEngine.UI;

// Character creator: body (gender, height, weight, muscle), face (width, jaw, nose, eyes, skin, eye colour),
// hair style/colour, beard, outfit and clothing colours, with live preview and expression test.
public static class Creator
{
    static HumanLook edit;
    static bool paid;
    const int ClothesPrice = 4000;

    public static void Open(bool shop)
    {
        paid = !shop;
        edit = Player.I.body.look.Clone();
        Rebuild(shop);
    }

    static void Rebuild(bool shop)
    {
        var p = UI.I.OpenPanel(Arabic.Fix(shop ? "ألبسة الرشيد - غيّر شكلك" : "تعديل الشخصية"), 760, 1000);
        p.anchorMin = p.anchorMax = p.pivot = new Vector2(1, .5f); p.anchoredPosition = new Vector2(-20, 0);
        float y = -100;
        void Row(string label, string val, System.Action prev, System.Action next)
        {
            UI.Label(p, label, 26, new Vector2(1, 1), new Vector2(-24, y), new Vector2(260, 60), TextAnchor.MiddleRight, new Color(.8f, .85f, 1f));
            UI.Btn(p, "‹", new Vector2(0, 1), new Vector2(24, y), new Vector2(70, 60), () => { prev(); Apply(); Rebuild(shop); }, null, 34);
            UI.Label(p, val, 26, new Vector2(0, 1), new Vector2(100, y), new Vector2(300, 60), TextAnchor.MiddleCenter, Color.white);
            UI.Btn(p, "›", new Vector2(0, 1), new Vector2(406, y), new Vector2(70, 60), () => { next(); Apply(); Rebuild(shop); }, null, 34);
            y -= 64;
        }
        void Slider01(string label, float v, System.Action<float> set)
        {
            UI.Label(p, label, 26, new Vector2(1, 1), new Vector2(-24, y), new Vector2(260, 60), TextAnchor.MiddleRight, new Color(.8f, .85f, 1f));
            UI.Btn(p, "−", new Vector2(0, 1), new Vector2(24, y), new Vector2(70, 60), () => { set(Mathf.Clamp01(v - .1f)); Apply(); Rebuild(shop); }, null, 34);
            var bar = UI.Box(p, new Vector2(0, 1), new Vector2(110, y - 22), new Vector2(280 * v, 16), new Color(.3f, .6f, 1f));
            UI.Btn(p, "+", new Vector2(0, 1), new Vector2(406, y), new Vector2(70, 60), () => { set(Mathf.Clamp01(v + .1f)); Apply(); Rebuild(shop); }, null, 34);
            y -= 64;
        }
        int Cyc(int v, int n, int d) => (v + d + n) % n;
        int ColorIndex(Color[] arr, Color c) { int bi = 0; float bd = 9; for (int i = 0; i < arr.Length; i++) { float d = Vector4.Distance(arr[i], c); if (d < bd) { bd = d; bi = i; } } return bi; }

        if (!shop)
        {
            Row("الجنس", edit.female ? "أنثى" : "ذكر", () => edit.female = !edit.female, () => edit.female = !edit.female);
            Slider01("الطول", Mathf.InverseLerp(.85f, 1.15f, edit.height), v => edit.height = Mathf.Lerp(.85f, 1.15f, v));
            Slider01("الوزن", edit.weight, v => edit.weight = v);
            Slider01("العضلات", edit.muscle, v => edit.muscle = v);
            Slider01("عرض الوجه", edit.faceWidth, v => edit.faceWidth = v);
            Slider01("الفك", edit.jaw, v => edit.jaw = v);
            Slider01("الأنف", edit.noseSize, v => edit.noseSize = v);
            Slider01("العيون", edit.eyeSize, v => edit.eyeSize = v);
            int si = ColorIndex(HumanLook.Skins, edit.skin);
            Row("لون البشرة", (si + 1).ToString(), () => edit.skin = HumanLook.Skins[Cyc(si, HumanLook.Skins.Length, -1)], () => edit.skin = HumanLook.Skins[Cyc(si, HumanLook.Skins.Length, 1)]);
            Row("اللحية", HumanLook.BeardNames[edit.beard], () => edit.beard = Cyc(edit.beard, 3, -1), () => edit.beard = Cyc(edit.beard, 3, 1));
        }
        Row("الشعر", HumanLook.HairNames[edit.hair], () => edit.hair = Cyc(edit.hair, HumanLook.HairNames.Length, -1), () => edit.hair = Cyc(edit.hair, HumanLook.HairNames.Length, 1));
        int hi = ColorIndex(HumanLook.Hairs, edit.hairColor);
        Row("لون الشعر", (hi + 1).ToString(), () => edit.hairColor = HumanLook.Hairs[Cyc(hi, HumanLook.Hairs.Length, -1)], () => edit.hairColor = HumanLook.Hairs[Cyc(hi, HumanLook.Hairs.Length, 1)]);
        Row("الملابس", HumanLook.OutfitNames[edit.outfit], () => edit.outfit = Cyc(edit.outfit, 5, -1), () => edit.outfit = Cyc(edit.outfit, 5, 1));
        int ci = ColorIndex(HumanLook.Cloth, edit.shirt), pi = ColorIndex(HumanLook.Cloth, edit.pants), shi = ColorIndex(HumanLook.Cloth, edit.shoes);
        Row("لون القميص", (ci + 1).ToString(), () => edit.shirt = HumanLook.Cloth[Cyc(ci, 10, -1)], () => edit.shirt = HumanLook.Cloth[Cyc(ci, 10, 1)]);
        Row("لون البنطلون", (pi + 1).ToString(), () => edit.pants = HumanLook.Cloth[Cyc(pi, 10, -1)], () => edit.pants = HumanLook.Cloth[Cyc(pi, 10, 1)]);
        Row("لون الحذاء", (shi + 1).ToString(), () => edit.shoes = HumanLook.Cloth[Cyc(shi, 10, -1)], () => edit.shoes = HumanLook.Cloth[Cyc(shi, 10, 1)]);
        var ex = Player.I.body.expression;
        string[] exN = { "عادي", "فرحان", "زعلان", "حزين", "مندهش" };
        Row("تعبير الوجه", exN[(int)ex], () => Player.I.body.expression = (Expression)Cyc((int)ex, 5, -1), () => Player.I.body.expression = (Expression)Cyc((int)ex, 5, 1));

        string ok = shop && !paid ? $"اشترِ ({ClothesPrice:N0} د.ع)" : "حفظ";
        UI.Btn(p, ok, new Vector2(.5f, 0), new Vector2(0, 24), new Vector2(400, 84), () =>
        {
            if (shop && !paid) { if (!Economy.I.Pay(ClothesPrice)) return; paid = true; }
            Game.I.look = edit.Clone(); UI.I.ClosePanel(); Game.I.Save(); UI.I.Say("تم الحفظ");
        }, new Color(.15f, .45f, .25f, .95f));
        // camera: look at the face
        Game.I.FocusCreator(true);
    }

    static void Apply() { Player.I.SetLook(edit); }
}
