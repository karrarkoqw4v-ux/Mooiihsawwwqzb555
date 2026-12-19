using System.Collections.Generic;
using UnityEngine;

public class Shops : MonoBehaviour
{
    public static Shops I;
    void Awake() { I = this; }

    public void Open(ShopKind k)
    {
        var e = Economy.I; var pl = Player.I;
        RectTransform p; var items = new List<(string, System.Action)>();
        switch (k)
        {
            case ShopKind.Food:
                p = UI.I.OpenPanel(Arabic.Fix("مطعم بغداد"));
                (string n, int price, int food)[] menu = { ("سمك مسكوف", 15000, 70), ("تكة ولحم", 9000, 50), ("فلافل", 1500, 20), ("كبة حلب", 3000, 30), ("قوزي على تمن", 18000, 90), ("شاي وكعك", 750, 8) };
                foreach (var m in menu) items.Add((Arabic.Fix($"{m.n} - {m.price:N0}"), () => { if (e.Pay(m.price)) { pl.hunger = Mathf.Min(100, pl.hunger + m.food); pl.health = Mathf.Min(100, pl.health + m.food * .3f); UI.I.Say("بالعافية!"); } }));
                break;
            case ShopKind.Market:
                p = UI.I.OpenPanel(Arabic.Fix("سوبرماركت الخير"));
                items.Add((Arabic.Fix("صمون وجبن - 1,000"), () => { if (e.Pay(1000)) pl.hunger = Mathf.Min(100, pl.hunger + 15); }));
                items.Add((Arabic.Fix("مي وعصير - 500"), () => { if (e.Pay(500)) pl.hunger = Mathf.Min(100, pl.hunger + 6); }));
                items.Add((Arabic.Fix("علبة إسعافات - 5,000"), () => { if (e.Pay(5000)) pl.health = 100; }));
                items.Add((Arabic.Fix("كارت رصيد - 5,000"), () => { if (e.Pay(5000)) UI.I.Say("تم شحن الرصيد"); }));
                break;
            case ShopKind.Clothes:
                UI.I.ClosePanel(); Creator.Open(true); return;
            case ShopKind.Jobs:
                p = UI.I.OpenPanel(Arabic.Fix("مكتب العمل"));
                items.Add((Arabic.Fix("سائق تكسي (توصيل ركاب)"), () => { e.job = "taxi"; UI.I.ClosePanel(); UI.I.Say("صرت سائق تكسي! اركب أي سيارة وقرّب من الركاب"); Missions.I.StartJob(); }));
                items.Add((Arabic.Fix("مندوب توصيل طلبات"), () => { e.job = "delivery"; UI.I.ClosePanel(); UI.I.Say("صرت مندوب توصيل!"); Missions.I.StartJob(); }));
                items.Add((Arabic.Fix("ترك الوظيفة"), () => { e.job = ""; UI.I.ClosePanel(); Missions.I.Cancel(); }));
                items.Add((Arabic.Fix("مهمة القصة التالية"), () => { UI.I.ClosePanel(); Missions.I.StartStory(); }));
                break;
            case ShopKind.CarDealer:
                p = UI.I.OpenPanel(Arabic.Fix("معرض سيارات دجلة"));
                for (int i = 0; i < CarSpec.All.Length; i++)
                {
                    int idx = i; var s = CarSpec.All[i];
                    items.Add((Arabic.Fix($"{s.name} - {s.price:N0}"), () => BuyCar(idx)));
                }
                if (pl.ownedCar)
                {
                    items.Add((Arabic.Fix("صلّح سيارتي - 2,000"), () => { if (e.Pay(2000)) { pl.ownedCar.Repair(); UI.I.Say("تصلّحت السيارة"); } }));
                    Color[] cols = { new Color(.75f, .05f, .05f), new Color(.05f, .1f, .5f), Color.black, Color.white, new Color(.85f, .65f, .1f), new Color(.1f, .45f, .2f) };
                    string[] names = { "أحمر", "أزرق", "أسود", "أبيض", "ذهبي", "أخضر" };
                    for (int c = 0; c < cols.Length; c++) { var cc = cols[c]; items.Add((Arabic.Fix("صبغ " + names[c] + " - 3,000"), () => { if (e.Pay(3000)) pl.ownedCar.SetColor(cc); })); }
                }
                break;
            default: return;
        }
        UI.I.List(p, items, 2);
    }

    void BuyCar(int idx)
    {
        var s = CarSpec.All[idx];
        if (!Economy.I.Pay(s.price)) return;
        var c = Car.Spawn(idx, s.taxi ? Color.white : new Color(.7f, .05f, .05f), City.I.dealerSpot + Vector3.up * .3f, Quaternion.LookRotation(Vector3.right));
        c.owned = true; Traffic.I.Register(c);
        Player.I.ownedCar = c;
        UI.I.ClosePanel();
        UI.I.Say($"مبروك السيارة الجديدة: {s.name}");
    }
}
