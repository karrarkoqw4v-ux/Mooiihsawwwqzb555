using System.Collections.Generic;
using UnityEngine;

public class Traffic : MonoBehaviour
{
    public static Traffic I;
    public int count = 22;
    readonly List<Car> cars = new List<Car>();
    readonly Color[] colors = { Color.white, new Color(.1f, .1f, .1f), new Color(.6f, .6f, .62f), new Color(.55f, .08f, .08f), new Color(.1f, .2f, .45f), new Color(.85f, .82f, .75f), new Color(.2f, .3f, .2f) };

    void Awake() { I = this; }

    public void SpawnAll(Vector3 around)
    {
        for (int i = 0; i < count; i++) SpawnOne(around, true);
        // parked cars along curbs
        for (int i = 0; i < 18; i++)
        {
            int k = Random.Range(0, City.NB + 1), l = Random.Range(0, City.NB);
            bool alongZ = Random.value < .5f;
            Vector3 a = alongZ ? City.Node(k, l) : City.Node(l, k);
            Vector3 dir = alongZ ? Vector3.forward : Vector3.right;
            float t = Random.Range(City.ROAD, City.P - City.ROAD);
            Vector3 side = Vector3.Cross(Vector3.up, dir) * (City.ROAD / 2 - 1.1f) * (Random.value < .5f ? 1 : -1);
            var c = Car.Spawn(Random.Range(0, CarSpec.All.Length - 1), colors[Random.Range(0, colors.Length)], a + dir * t + side, Quaternion.LookRotation(Vector3.Dot(side, Vector3.Cross(Vector3.up, dir)) > 0 ? dir : -dir));
            cars.Add(c);
        }
    }

    void SpawnOne(Vector3 around, bool anywhere)
    {
        var n0 = City.NearestNode(around + new Vector3(Random.Range(-250, 250), 0, Random.Range(-250, 250)));
        Vector2Int[] ds = { Vector2Int.right, Vector2Int.left, Vector2Int.up, Vector2Int.down };
        var d = ds[Random.Range(0, 4)];
        var n1 = n0 + d; if (!City.ValidNode(n1)) { n1 = n0 - d; d = -d; }
        Vector3 a = City.Node(n0.x, n0.y), b = City.Node(n1.x, n1.y);
        Vector3 dir = (b - a).normalized;
        Vector3 p = a + dir * Random.Range(12f, City.P - 12f) + Vector3.Cross(Vector3.up, dir) * 3.4f;
        if (Physics.CheckSphere(p + Vector3.up, 3f, ~0, QueryTriggerInteraction.Ignore) && !anywhere) return;
        int spec = Random.value < .25f ? 1 : Random.Range(0, CarSpec.All.Length);
        Color col = spec == 1 ? Color.white : colors[Random.Range(0, colors.Length)];
        var car = Car.Spawn(spec, col, p, Quaternion.LookRotation(dir));
        car.gameObject.AddComponent<TrafficDriver>().Init(car, n0, n1);
        // visible driver
        var drv = new GameObject("Driver").AddComponent<Human>();
        var look = new HumanLook(); look.Randomize(new System.Random(Random.Range(0, 99999)));
        drv.Build(look); drv.pose = Pose.Drive;
        drv.transform.SetParent(car.seat, false);
        car.driver = drv;
        cars.Add(car);
    }

    float recycleT;
    void Update()
    {
        recycleT -= Time.deltaTime;
        if (recycleT > 0 || !Player.I) return;
        recycleT = 1.5f;
        Vector3 pp = Player.I.transform.position;
        // recycle far AI cars around the player (keeps density near the player)
        for (int i = cars.Count - 1; i >= 0; i--)
        {
            var c = cars[i];
            if (!c) { cars.RemoveAt(i); continue; }
            if (c.playerControlled || c.owned) continue;
            bool far = (c.transform.position - pp).sqrMagnitude > 300 * 300;
            if (far && c.GetComponent<TrafficDriver>())
            {
                cars.RemoveAt(i); Destroy(c.gameObject);
                SpawnOne(pp, false);
            }
        }
    }

    public void Register(Car c) { if (!cars.Contains(c)) cars.Add(c); }
    public IEnumerable<Car> Cars => cars;
}
