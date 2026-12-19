using System.Collections.Generic;
using UnityEngine;

public enum Activity { Walk, Idle, Talk, Sit, Shop, Flee, Down }

public class Pedestrians : MonoBehaviour
{
    public static Pedestrians I;
    public int count = 36;
    readonly List<Pedestrian> peds = new List<Pedestrian>();
    void Awake() { I = this; }

    public void SpawnAll(Vector3 around)
    {
        for (int i = 0; i < count; i++)
        {
            var h = new GameObject("Citizen").AddComponent<Human>();
            var look = new HumanLook(); look.Randomize(new System.Random(i * 7919 + 3));
            h.Build(look);
            var p = h.gameObject.AddComponent<Pedestrian>();
            Vector3 pos = RandomSidewalk(around, 160);
            p.Init(h, pos);
            peds.Add(p);
        }
    }

    public static Vector3 RandomSidewalk(Vector3 around, float radius)
    {
        var n = City.NearestNode(around + new Vector3(Random.Range(-radius, radius), 0, Random.Range(-radius, radius)));
        n.x = Mathf.Clamp(n.x, 0, City.NB - 1); n.y = Mathf.Clamp(n.y, 0, City.NB - 1);
        float x = City.Line(n.x) + City.ROAD / 2 + 2f, z = City.Line(n.y) + City.ROAD / 2 + 2f + Random.Range(0, City.BLOCK - 4);
        return new Vector3(x, City.CURB, z);
    }

    public void Adopt(Human h, Vector3 pos)
    {
        h.pose = Pose.Stand;
        var p = h.gameObject.AddComponent<Pedestrian>();
        p.Init(h, pos);
        peds.Add(p);
    }

    public Pedestrian Nearest(Pedestrian me, float maxD)
    {
        Pedestrian best = null; float bd = maxD;
        foreach (var p in peds) { if (p == me || !p) continue; float d = Vector3.Distance(p.transform.position, me.transform.position); if (d < bd) { bd = d; best = p; } }
        return best;
    }

    public Pedestrian NearestToPlayer(float maxD)
    {
        Pedestrian best = null; float bd = maxD;
        foreach (var p in peds) { if (!p || p.isPassenger) continue; float d = Vector3.Distance(p.transform.position, Player.I.Position); if (d < bd) { bd = d; best = p; } }
        return best;
    }

    float t;
    void Update()
    {
        t -= Time.deltaTime; if (t > 0 || !Player.I) return; t = 1;
        Vector3 pp = Player.I.Position;
        float night = Sky.I ? Sky.I.NightFactor : 0;
        int active = Mathf.RoundToInt(peds.Count * Mathf.Lerp(1, .35f, night)); // fewer people at night (they are home)
        for (int i = 0; i < peds.Count; i++)
        {
            var p = peds[i]; if (!p) continue;
            if (p.isPassenger) continue;
            bool far = (p.transform.position - pp).sqrMagnitude > 170 * 170;
            if (far && p.act != Activity.Down)
            {
                // teleport far citizens to a sidewalk near the player (keeps the street alive)
                p.Relocate(RandomSidewalk(pp, 120));
            }
            bool on = i < active || (p.transform.position - pp).sqrMagnitude < 30 * 30;
            if (p.gameObject.activeSelf != on) p.gameObject.SetActive(on);
        }
    }
}
