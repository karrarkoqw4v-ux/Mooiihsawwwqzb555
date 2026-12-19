using System.Collections.Generic;
using UnityEngine;

// Money, property ownership, cars, jobs, shops.
public class Economy : MonoBehaviour
{
    public static Economy I;
    public int money = 5000;
    public List<int> houses = new List<int>();
    public int homeId = -1;
    public string job = "";
    public float jobXp;
    void Awake() { I = this; }

    public bool Pay(int amount)
    {
        if (money < amount) { UI.I.Say("ما عندك فلوس كافية"); return false; }
        money -= amount; Sfx.Play(Sfx.Coin(), Player.I.Position, .4f, 0); return true;
    }
    public void Earn(int amount, string why)
    {
        money += amount; Sfx.Play(Sfx.Coin(), Player.I.Position, .5f, 0);
        UI.I.Say($"+{amount:N0} د.ع  {why}");
    }

    public void HouseAction(City.House h)
    {
        var p = UI.I.OpenPanel(Arabic.Fix(houses.Contains(h.id) ? "بيتك" : "بيت للبيع"), 900, 520);
        var items = new List<(string, System.Action)>();
        if (!houses.Contains(h.id))
            items.Add((Arabic.Fix($"اشترِ البيت ({h.price:N0} د.ع)"), () => { if (Pay(h.price)) { houses.Add(h.id); homeId = h.id; UI.I.ClosePanel(); UI.I.Say("مبروك! صار عندك بيت. تقدر تنام وتحفظ اللعبة هنا"); Game.I.Save(); } }));
        else
        {
            items.Add((Arabic.Fix("نام للصبح (حفظ)"), () => { Sky.I.hour = 7; Sky.I.day++; Player.I.health = 100; Game.I.Save(); UI.I.ClosePanel(); UI.I.Say("صباح الخير! تم الحفظ"); }));
            items.Add((Arabic.Fix("اجعله بيتي الرئيسي"), () => { homeId = h.id; UI.I.ClosePanel(); UI.I.Say("صار بيتك الرئيسي"); }));
            items.Add((Arabic.Fix("غيّر ملابسي وشكلي"), () => { UI.I.ClosePanel(); Creator.Open(false); }));
        }
        UI.I.List(p, items, 1);
    }
}

