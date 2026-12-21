using System.Collections.Generic;
using UnityEngine;

public enum ShopKind { Food, Clothes, Market, CarDealer, House, Jobs }

public class Interactable
{
    public Vector3 pos; public float radius = 2.2f; public string label; public System.Action action;
    public GameObject owner;
}

// Procedural city: road grid, sidewalks, buildings with tiled facades, enterable shops and houses,
// parks, trees, street lamps, traffic lights. Blocks are streamed in/out and detail is LOD-culled by distance.
public class City : MonoBehaviour
{
    public static City I;
    public const int NB = 8;          // blocks per side
    public const float ROAD = 14f;    // road width
    public const float BLOCK = 64f;   // block incl. sidewalk
    public const float P = BLOCK + ROAD;
    public const float SIDEWALK = 4f;
    public const float CURB = 0.15f;
    public static float Size => NB * P;

    public readonly List<Interactable> interactables = new List<Interactable>();
    public readonly List<Transform> lamps = new List<Transform>();
    readonly List<GameObject> blocks = new List<GameObject>();
    readonly List<GameObject> blockDetail = new List<GameObject>();
    readonly List<Vector3> blockCenters = new List<Vector3>();
    readonly List<Material> windowMats = new List<Material>();
    readonly List<Material> leafMats = new List<Material>();
    readonly List<Renderer[]> tlHeads = new List<Renderer[]>();
    readonly List<Vector2Int> tlNodes = new List<Vector2Int>();
    Material lampMat, roadMat, redOn, yellowOn, greenOn, lightOff;
    Light[] lightPool;
    Font font;
    System.Random rnd = new System.Random(1234);

    public float R(float a, float b) => a + (float)rnd.NextDouble() * (b - a);

    public static float Line(int k) => k * P;   // road centreline coordinate
    public static Vector3 Node(int k, int l) => new Vector3(Line(k), 0, Line(l));

    void Awake()
    {
        I = this;
        font = UI.ArabicFont();
        lampMat = Mats.Emissive(new Color(1, .95f, .8f), Color.black, null, null, "lampHead");
        redOn = Mats.Emissive(new Color(.3f, .02f, .02f), new Color(4, .2f, .1f), null, null, "tlR");
        yellowOn = Mats.Emissive(new Color(.3f, .25f, .02f), new Color(4, 3, .2f), null, null, "tlY");
        greenOn = Mats.Emissive(new Color(.02f, .3f, .1f), new Color(.2f, 4, 1.2f), null, null, "tlG");
        lightOff = Mats.Lit(new Color(.08f, .08f, .08f), .6f);
        Build();
        lightPool = new Light[8];
        for (int i = 0; i < lightPool.Length; i++)
        {
            var g = new GameObject("PoolLight"); g.transform.SetParent(transform);
            lightPool[i] = g.AddComponent<Light>(); lightPool[i].type = LightType.Point; lightPool[i].range = 18;
            lightPool[i].color = new Color(1, .82f, .55f); lightPool[i].intensity = 0; lightPool[i].shadows = LightShadows.None;
        }
    }

    // ---------------- build ----------------
    void Build()
    {
        BuildGround();
        BuildRoads();
        for (int i = 0; i < NB; i++)
            for (int j = 0; j < NB; j++)
                BuildBlock(i, j);
        for (int k = 0; k <= NB; k++)
            for (int l = 0; l <= NB; l++)
                BuildIntersection(k, l);
    }

    void BuildGround()
    {
        var tex = Mats.Noise(256, new Color(.36f, .33f, .27f), new Color(.45f, .41f, .33f), 6, 3, .2f);
        var m = Mats.Lit(Color.white, .05f, 0, tex, "ground");
        m.SetTextureScale("_BaseMap", Vector2.one * 80);
        var g = MeshKit.Obj("Ground", MeshKit.Box(new Vector3(Size + 400, 0.2f, Size + 400)), m, transform, new Vector3(Size / 2, -0.11f, Size / 2), false);
        g.AddComponent<BoxCollider>();
        g.GetComponent<MeshRenderer>().receiveShadows = true;
    }

    void BuildRoads()
    {
        var tex = Mats.Road(5);
        roadMat = Mats.Lit(Color.white, .25f, 0, tex, "road");
        var v = new List<Vector3>(); var n = new List<Vector3>(); var uv = new List<Vector2>(); var t = new List<int>();
        float len = Size;
        for (int k = 0; k <= NB; k++)
        {
            // segments between intersections, along X (at z = Line(k)) and along Z (at x = Line(k))
            for (int s = 0; s < NB; s++)
            {
                float a = Line(s) + ROAD / 2, b = Line(s + 1) - ROAD / 2, mid = (a + b) / 2, L = b - a;
                RoadQuad(v, n, uv, t, new Vector3(mid, 0.01f, Line(k)), Vector3.right, L);
                RoadQuad(v, n, uv, t, new Vector3(Line(k), 0.01f, mid), Vector3.forward, L);
            }
        }
        var go = MeshKit.Obj("Roads", MeshKit.Build(v, n, uv, t), roadMat, transform, Vector3.zero, false);
        go.isStatic = true;
        // zebra crossings
        var zebra = Mats.Lit(Color.white, .2f, 0, Mats.Stripes(64, 64, new Color(.85f, .85f, .82f, 1), new Color(.2f, .2f, .21f, 1), 8, true), "zebra");
        var zv = new List<Vector3>(); var zn = new List<Vector3>(); var zu = new List<Vector2>(); var zt = new List<int>();
        for (int k = 0; k <= NB; k++)
            for (int l = 0; l <= NB; l++)
            {
                Vector3 c = Node(k, l);
                float o = ROAD / 2 + 2f;
                if (l < NB) MeshKit.AddQuad(zv, zn, zu, zt, c + new Vector3(0, .02f, o), Vector3.up, Vector3.right, Vector3.forward, ROAD / 2 - .5f, 1.6f, 0);
                if (l > 0) MeshKit.AddQuad(zv, zn, zu, zt, c + new Vector3(0, .02f, -o), Vector3.up, Vector3.right, Vector3.forward, ROAD / 2 - .5f, 1.6f, 0);
                if (k < NB) MeshKit.AddQuad(zv, zn, zu, zt, c + new Vector3(o, .02f, 0), Vector3.up, Vector3.forward, Vector3.left, ROAD / 2 - .5f, 1.6f, 0);
                if (k > 0) MeshKit.AddQuad(zv, zn, zu, zt, c + new Vector3(-o, .02f, 0), Vector3.up, Vector3.forward, Vector3.left, ROAD / 2 - .5f, 1.6f, 0);
            }
        MeshKit.Obj("Zebras", MeshKit.Build(zv, zn, zu, zt), zebra, transform, Vector3.zero, false).isStatic = true;
        // intersections (plain asphalt)
        var iv = new List<Vector3>(); var inn = new List<Vector3>(); var iu = new List<Vector2>(); var it = new List<int>();
        for (int k = 0; k <= NB; k++)
            for (int l = 0; l <= NB; l++)
                MeshKit.AddQuad(iv, inn, iu, it, Node(k, l) + Vector3.up * .012f, Vector3.up, Vector3.right, Vector3.forward, ROAD / 2, ROAD / 2, .02f);
        var asphalt = Mats.Lit(Color.white, .25f, 0, Mats.Noise(128, new Color(.16f, .16f, .17f), new Color(.22f, .22f, .23f), 12, 9, .3f), "asphalt");
        MeshKit.Obj("Intersections", MeshKit.Build(iv, inn, iu, it), asphalt, transform, Vector3.zero, false).isStatic = true;
    }

    void RoadQuad(List<Vector3> v, List<Vector3> n, List<Vector2> uv, List<int> t, Vector3 c, Vector3 dir, float len)
    {
        Vector3 side = Vector3.Cross(Vector3.up, dir);
        int i = v.Count;
        v.Add(c - dir * len / 2 - side * ROAD / 2); v.Add(c - dir * len / 2 + side * ROAD / 2);
        v.Add(c + dir * len / 2 + side * ROAD / 2); v.Add(c + dir * len / 2 - side * ROAD / 2);
        for (int k = 0; k < 4; k++) n.Add(Vector3.up);
        float vl = len / 6f;
        uv.Add(new Vector2(0, 0)); uv.Add(new Vector2(1, 0)); uv.Add(new Vector2(1, vl)); uv.Add(new Vector2(0, vl));
        // ensure upward facing
        Vector3 nn = Vector3.Cross(v[i + 2] - v[i], v[i + 1] - v[i]);
        if (nn.y > 0) { t.Add(i); t.Add(i + 2); t.Add(i + 1); t.Add(i); t.Add(i + 3); t.Add(i + 2); }
        else { t.Add(i); t.Add(i + 1); t.Add(i + 2); t.Add(i); t.Add(i + 2); t.Add(i + 3); }
    }

    // ---------------- traffic lights ----------------
    void BuildIntersection(int k, int l)
    {
        Vector3 c = Node(k, l);
        var poleMat = Mats.Lit(new Color(.2f, .22f, .22f), .5f, .6f);
        var heads = new List<Renderer>();
        // two poles on opposite corners, each with heads facing both directions
        for (int q = 0; q < 2; q++)
        {
            float sx = q == 0 ? 1 : -1;
            Vector3 p = c + new Vector3(sx * (ROAD / 2 + 0.8f), 0, sx * (ROAD / 2 + 0.8f));
            if (p.x < 0 || p.z < 0 || p.x > Size || p.z > Size) continue;
            var pole = MeshKit.Obj("TLPole", MeshKit.Cylinder(.09f, 4.2f, 8), poleMat, transform, p + Vector3.up * 2.1f);
            pole.isStatic = true;
            for (int axis = 0; axis < 2; axis++)
            {
                Vector3 face = axis == 0 ? new Vector3(sx, 0, 0) : new Vector3(0, 0, sx);
                // axis 0 lights are seen by cars moving along X; axis 1 by cars moving along Z
                var box = MeshKit.Obj("TLBox", MeshKit.Box(new Vector3(.35f, 1.0f, .3f)), Mats.Lit(new Color(.1f, .1f, .1f), .4f), transform, p + Vector3.up * 3.6f + face * .25f);
                box.transform.rotation = Quaternion.LookRotation(face);
                for (int b = 0; b < 3; b++)
                {
                    var bulb = MeshKit.Obj("Bulb", MeshKit.Ellipsoid(.11f, .11f, .05f, 10, 6), lightOff, box.transform, new Vector3(0, .3f - b * .3f, .16f), false);
                    heads.Add(bulb.GetComponent<Renderer>());
                }
            }
        }
        tlHeads.Add(heads.ToArray());
        tlNodes.Add(new Vector2Int(k, l));
    }

    // 0 = green, 1 = yellow, 2 = red for traffic moving along axis (0 = X, 1 = Z)
    public static int LightState(int k, int l, int axis)
    {
        float cyc = 30f, t = Mathf.Repeat(Time.time + (k * 7 + l * 3), cyc);
        int xs = t < 12 ? 0 : t < 15 ? 1 : 2;
        int zs = t < 15 ? 2 : t < 27 ? 0 : t < 30 ? 1 : 2;
        return axis == 0 ? xs : zs;
    }

    void UpdateLights()
    {
        for (int i = 0; i < tlHeads.Count; i++)
        {
            var h = tlHeads[i]; var nd = tlNodes[i];
            int sX = LightState(nd.x, nd.y, 0), sZ = LightState(nd.x, nd.y, 1);
            for (int b = 0; b < h.Length; b++)
            {
                int group = b / 3, bulb = b % 3; int axis = group % 2;
                int s = axis == 0 ? sX : sZ;
                Material want = bulb == 0 ? (s == 2 ? redOn : lightOff) : bulb == 1 ? (s == 1 ? yellowOn : lightOff) : (s == 0 ? greenOn : lightOff);
                if (h[b].sharedMaterial != want) h[b].sharedMaterial = want;
            }
        }
    }

    // ---------------- blocks ----------------
    void BuildBlock(int i, int j)
    {
        var root = new GameObject($"Block_{i}_{j}"); root.transform.SetParent(transform);
        var detail = new GameObject("Detail"); detail.transform.SetParent(root.transform);
        float x0 = Line(i) + ROAD / 2, z0 = Line(j) + ROAD / 2;
        Vector3 center = new Vector3(x0 + BLOCK / 2, 0, z0 + BLOCK / 2);
        root.transform.position = center;
        blocks.Add(root); blockDetail.Add(detail); blockCenters.Add(center);

        // sidewalk slab
        var paveTex = Mats.Noise(128, new Color(.62f, .6f, .56f), new Color(.7f, .68f, .63f), 24, 11, .25f);
        var pave = Mats.Lit(Color.white, .15f, 0, paveTex, "pave");
        pave.SetTextureScale("_BaseMap", Vector2.one * 1f);
        var slab = MeshKit.Obj("Sidewalk", MeshKit.Box(new Vector3(BLOCK, CURB, BLOCK), 0.25f), pave, root.transform, new Vector3(0, CURB / 2, 0), false);
        slab.AddComponent<BoxCollider>(); slab.isStatic = true;

        // block type by distance from centre
        float dc = Vector2.Distance(new Vector2(i, j), new Vector2(NB / 2f - .5f, NB / 2f - .5f));
        double r = rnd.NextDouble();
        string type = dc < 1.6f ? (r < .7 ? "tower" : "mixed") : dc < 3f ? (r < .15 ? "park" : r < .6 ? "mixed" : "shops") : (r < .2 ? "park" : r < .75 ? "homes" : "mixed");
        if (i == 3 && j == 3) type = "shops";
        if (i == 4 && j == 3) type = "dealer";
        if (i == 3 && j == 4) type = "homes";

        float inner = BLOCK - SIDEWALK * 2;
        switch (type)
        {
            case "park": Park(root.transform, detail.transform, inner); break;
            case "dealer": Dealer(root.transform, detail.transform, inner); break;
            default:
                // 2x2 lots
                for (int a = 0; a < 2; a++)
                    for (int b = 0; b < 2; b++)
                    {
                        Vector3 lp = new Vector3((a - .5f) * inner / 2, CURB, (b - .5f) * inner / 2);
                        // facing: towards nearest road edge
                        Vector3 face = Mathf.Abs(lp.x) > Mathf.Abs(lp.z) ? new Vector3(Mathf.Sign(lp.x), 0, 0) : new Vector3(0, 0, Mathf.Sign(lp.z));
                        if (a == b) face = new Vector3(0, 0, Mathf.Sign(lp.z)); else face = new Vector3(Mathf.Sign(lp.x), 0, 0);
                        float lot = inner / 2 - 2;
                        if (type == "tower") Building(root.transform, lp, lot, Mathf.RoundToInt(R(8, 22)), face, false);
                        else if (type == "homes")
                        {
                            if (a == 0 && b == 0 || rnd.NextDouble() < .25) EnterableRoom(root.transform, detail.transform, lp, face, ShopKind.House, 2);
                            else Building(root.transform, lp, lot - 6, Mathf.RoundToInt(R(2, 3)), face, true);
                        }
                        else if (type == "shops")
                        {
                            ShopKind[] kinds = { ShopKind.Food, ShopKind.Clothes, ShopKind.Market, ShopKind.Jobs };
                            EnterableRoom(root.transform, detail.transform, lp, face, kinds[a * 2 + b], Mathf.RoundToInt(R(3, 6)));
                        }
                        else
                        {
                            if (rnd.NextDouble() < .3) EnterableRoom(root.transform, detail.transform, lp, face, rnd.NextDouble() < .5 ? ShopKind.Food : ShopKind.Market, Mathf.RoundToInt(R(3, 7)));
                            else Building(root.transform, lp, lot, Mathf.RoundToInt(R(4, 10)), face, false);
                        }
                    }
                break;
        }
        // street trees and lamps along sidewalks
        for (int s = 0; s < 4; s++)
        {
            Vector3 dir = Quaternion.Euler(0, 90 * s, 0) * Vector3.forward;
            Vector3 side = Quaternion.Euler(0, 90 * s, 0) * Vector3.right;
            for (int q = -1; q <= 1; q++)
            {
                Vector3 p = dir * (BLOCK / 2 - 1.1f) + side * q * 18 + Vector3.up * CURB;
                if (q == 0) Lamp(root.transform, p, dir);
                else if (rnd.NextDouble() < .7) Tree(detail.transform, p + side * 4, R(.8f, 1.2f));
            }
        }
    }

    Color[] wallColors = { new Color(.86f, .8f, .68f), new Color(.78f, .72f, .62f), new Color(.7f, .66f, .62f), new Color(.82f, .78f, .74f), new Color(.62f, .52f, .42f), new Color(.9f, .88f, .82f), new Color(.55f, .6f, .66f) };

    Material FacadeMat(int seed, bool homes)
    {
        var r = new System.Random(seed);
        Color wall = wallColors[r.Next(wallColors.Length)];
        Color frame = homes ? new Color(.35f, .25f, .18f) : new Color(.25f, .27f, .3f);
        Color glass = new Color(.22f, .3f, .38f);
        Mats.Facade(wall, frame, glass, seed, out var alb, out var em);
        var m = Mats.Emissive(Color.white, Color.black, alb, em, "facade" + seed);
        m.SetFloat("_Smoothness", .25f);
        windowMats.Add(m);
        return m;
    }

    int facadeSeed;
    Material[] facadeCache;
    Material Facade(bool homes)
    {
        if (facadeCache == null) { facadeCache = new Material[10]; for (int i = 0; i < 10; i++) facadeCache[i] = FacadeMat(100 + i, i >= 7); }
        facadeSeed++;
        return homes ? facadeCache[7 + rnd.Next(3)] : facadeCache[rnd.Next(7)];
    }

    void Building(Transform parent, Vector3 pos, float lot, int floors, Vector3 face, bool homes)
    {
        float w = lot * R(.75f, 1f), d = lot * R(.75f, 1f), h = floors * 3.2f;
        var mat = Facade(homes);
        var v = new List<Vector3>(); var n = new List<Vector3>(); var uv = new List<Vector2>(); var t = new List<int>();
        MeshKit.AddBox(v, n, uv, t, new Vector3(0, h / 2, 0), new Vector3(w, h, d), 1f / 3.1f, true, true);
        var go = MeshKit.Obj("Building", MeshKit.Build(v, n, uv, t), mat, parent, pos);
        go.isStatic = true;
        var col = go.AddComponent<BoxCollider>(); col.center = new Vector3(0, h / 2, 0); col.size = new Vector3(w, h, d);
        // roof + parapet
        var roof = Mats.Lit(new Color(.42f, .41f, .4f), .1f);
        MeshKit.Obj("Roof", MeshKit.Box(new Vector3(w, .4f, d)), roof, go.transform, new Vector3(0, h + .2f, 0)).isStatic = true;
        if (floors > 6)
        {
            MeshKit.Obj("RoofBox", MeshKit.Box(new Vector3(w * .3f, 2.5f, d * .3f)), roof, go.transform, new Vector3(R(-w / 4, w / 4), h + 1.6f, R(-d / 4, d / 4))).isStatic = true;
            // water tanks are common on Iraqi roofs
            var tank = MeshKit.Obj("Tank", MeshKit.Cylinder(.7f, 1.6f, 12), Mats.Lit(new Color(.85f, .85f, .82f), .4f), go.transform, new Vector3(R(-w / 3, w / 3), h + 1.2f, R(-d / 3, d / 3)));
            tank.isStatic = true;
        }
        if (homes)
        {
            // boundary wall with gate
            var wallM = Mats.Lit(new Color(.8f, .74f, .62f), .1f);
            float L = lot;
            var bw = MeshKit.Obj("Wall", MeshKit.Box(new Vector3(L, 1.8f, .25f)), wallM, parent, pos + face * (L / 2) + Vector3.up * .9f);
            bw.transform.rotation = Quaternion.LookRotation(face);
            // gate opening: split look with a dark metal gate panel
            var gate = MeshKit.Obj("Gate", MeshKit.Box(new Vector3(3f, 1.9f, .3f)), Mats.Lit(new Color(.15f, .2f, .25f), .5f, .6f), bw.transform, new Vector3(0, .05f, 0));
        }
    }

    // Enterable shop / house: hollow ground floor with a door opening, interior furniture and an interaction point.
    void EnterableRoom(Transform parent, Transform detail, Vector3 pos, Vector3 face, ShopKind kind, int floors)
    {
        float W = 12, D = 10, H = 4f, th = .25f;
        var root = new GameObject(kind + "Shop").transform; root.SetParent(parent, false); root.localPosition = pos;
        root.rotation = Quaternion.LookRotation(face);
        var mat = Facade(kind == ShopKind.House);
        var inWall = Mats.Lit(kind == ShopKind.House ? new Color(.9f, .86f, .78f) : new Color(.94f, .93f, .9f), .2f);
        var floorTex = Mats.Stripes(64, 64, new Color(.75f, .72f, .66f, 1), new Color(.68f, .65f, .6f, 1), 2, true);
        var floorM = Mats.Lit(Color.white, .5f, 0, floorTex, "floor" + kind);
        // each wall = outer facade half + inner plaster half; inward = direction towards room centre
        void Wall(Vector3 c, Vector3 s)
        {
            Vector3 inward = s.x > s.z ? new Vector3(0, 0, -Mathf.Sign(c.z)) : new Vector3(-Mathf.Sign(c.x), 0, 0);
            Vector3 half = s.x > s.z ? new Vector3(s.x, s.y, s.z / 2) : new Vector3(s.x / 2, s.y, s.z);
            float q = (s.x > s.z ? s.z : s.x) / 4;
            var g = MeshKit.Obj("W", MeshKit.Box(half, 1f / 3.1f, true), mat, root, c - inward * q);
            g.AddComponent<BoxCollider>().size = half;
            MeshKit.Obj("Wi", MeshKit.Box(half - new Vector3(.01f, .01f, .01f), 0, true), inWall, root, c + inward * q, false);
        }
        float door = 2.4f;
        // front wall with door (front = +z local)
        float side = (W - door) / 2;
        Wall(new Vector3(-(door / 2 + side / 2), H / 2, D / 2), new Vector3(side, H, th));
        Wall(new Vector3(door / 2 + side / 2, H / 2, D / 2), new Vector3(side, H, th));
        Wall(new Vector3(0, H - .4f, D / 2), new Vector3(door, .8f, th));
        Wall(new Vector3(0, H / 2, -D / 2), new Vector3(W, H, th));
        Wall(new Vector3(-W / 2, H / 2, 0), new Vector3(th, H, D));
        Wall(new Vector3(W / 2, H / 2, 0), new Vector3(th, H, D));
        MeshKit.Obj("Floor", MeshKit.Box(new Vector3(W, .05f, D), .5f), floorM, root, new Vector3(0, .025f, 0), false).AddComponent<BoxCollider>();
        var ceil = MeshKit.Obj("Ceil", MeshKit.Box(new Vector3(W, .2f, D), 0, true), inWall, root, new Vector3(0, H + .1f, 0));
        ceil.AddComponent<BoxCollider>();
        // upper floors
        if (floors > 1)
        {
            float uh = (floors - 1) * 3.2f;
            var v = new List<Vector3>(); var n = new List<Vector3>(); var uv = new List<Vector2>(); var t = new List<int>();
            MeshKit.AddBox(v, n, uv, t, new Vector3(0, uh / 2, 0), new Vector3(W, uh, D), 1f / 3.1f, true, false);
            var up = MeshKit.Obj("Upper", MeshKit.Build(v, n, uv, t), mat, root, new Vector3(0, H + .2f, 0));
            var bc = up.AddComponent<BoxCollider>(); bc.center = new Vector3(0, uh / 2, 0); bc.size = new Vector3(W, uh, D);
        }
        // interior light (only enabled near player via detail LOD)
        var lgo = new GameObject("RoomLight"); lgo.transform.SetParent(detail, false);
        lgo.transform.position = root.TransformPoint(new Vector3(0, H - .5f, 0));
        var l = lgo.AddComponent<Light>(); l.type = LightType.Point; l.range = 11; l.intensity = 1.6f; l.color = new Color(1, .93f, .82f); l.shadows = LightShadows.None;

        string title; Color signC;
        switch (kind)
        {
            case ShopKind.Food: title = "مطعم بغداد"; signC = new Color(.75f, .2f, .12f); break;
            case ShopKind.Clothes: title = "ألبسة الرشيد"; signC = new Color(.45f, .2f, .6f); break;
            case ShopKind.Market: title = "سوبرماركت الخير"; signC = new Color(.15f, .5f, .25f); break;
            case ShopKind.Jobs: title = "مكتب العمل"; signC = new Color(.15f, .3f, .6f); break;
            default: title = "بيت للبيع"; signC = new Color(.55f, .4f, .2f); break;
        }
        // sign board + awning
        var sign = MeshKit.Obj("Sign", MeshKit.Box(new Vector3(W * .8f, .9f, .15f)), Mats.Emissive(signC, signC * .6f, null, null, "sign" + kind), root, new Vector3(0, H + .7f, D / 2 + .15f));
        Label(sign.transform, title, new Vector3(0, 0, .09f), .5f, Color.white);
        if (kind != ShopKind.House)
        {
            var aw = MeshKit.Obj("Awning", MeshKit.Frustum(new Vector2(W * .7f, .1f), new Vector2(W * .7f, 1.6f), .05f, .8f), Mats.Lit(signC * 1.1f, .3f), root, new Vector3(0, H - .2f, D / 2 + .1f));
            aw.transform.localRotation = Quaternion.Euler(-12, 0, 0);
        }

        // furniture
        var wood = Mats.Lit(new Color(.45f, .3f, .18f), .35f);
        var ownerSpot = new Vector3(0, 0, -D / 2 + 2.2f);
        if (kind == ShopKind.House)
        {
            Furn(root, detail, wood, new Vector3(-W / 2 + 1.5f, .3f, -D / 2 + 1.4f), new Vector3(2, .6f, 2.6f));        // bed
            Furn(root, detail, Mats.Lit(new Color(.9f, .9f, .95f), .1f), new Vector3(-W / 2 + 1.5f, .65f, -D / 2 + 1.4f), new Vector3(1.9f, .15f, 2.5f));
            Furn(root, detail, Mats.Lit(new Color(.3f, .35f, .5f), .1f), new Vector3(W / 2 - 1.2f, .4f, 0), new Vector3(1, .8f, 3));   // sofa
            Furn(root, detail, wood, new Vector3(1, .4f, 0), new Vector3(1.6f, .8f, 1));           // table
            var carpet = MeshKit.Obj("Carpet", MeshKit.Box(new Vector3(4, .02f, 3)), Mats.Lit(new Color(.55f, .12f, .12f), .05f), detail, root.TransformPoint(new Vector3(1, .06f, 0)), false);
            carpet.transform.rotation = root.rotation;
        }
        else
        {
            Furn(root, detail, wood, new Vector3(0, .55f, -D / 2 + 3.2f), new Vector3(4, 1.1f, .8f)); // counter
            for (int s = -1; s <= 1; s += 2)
                for (int k = 0; k < 2; k++)
                {
                    Vector3 sp = new Vector3(s * (W / 2 - .6f), 1, -1 + k * 3);
                    Furn(root, detail, Mats.Lit(new Color(.7f, .7f, .72f), .3f, .5f), sp, new Vector3(.8f, 2, 2.4f));
                    for (int pr = 0; pr < 6; pr++)
                    {
                        Color pc = Color.HSVToRGB((float)rnd.NextDouble(), .6f, .8f);
                        Furn(root, detail, Mats.Lit(pc, .3f), sp + new Vector3(s * -.45f, -.6f + (pr % 3) * .6f, -.8f + (pr / 3) * 1.6f), new Vector3(.25f, .4f, .5f), false);
                    }
                }
        }

        Vector3 inside = root.TransformPoint(kind == ShopKind.House ? new Vector3(0, 0, 0) : new Vector3(0, 0, -D / 2 + 4.2f));
        var it = new Interactable { pos = inside, radius = 2.5f, owner = root.gameObject };
        if (kind == ShopKind.House)
        {
            var house = new House { root = root, price = 25000 + rnd.Next(0, 6) * 5000, id = houseCount++ };
            house.entrance = root.TransformPoint(new Vector3(0, .2f, D / 2 + 1.5f));
            houses.Add(house);
            it.label = "البيت"; it.action = () => Economy.I.HouseAction(house);
        }
        else
        {
            var keeper = new HumanLook(); keeper.Randomize(new System.Random(rnd.Next()));
            Game.I.pendingKeepers.Add((root.TransformPoint(ownerSpot), root.rotation, keeper, detail));
            it.label = kind == ShopKind.Jobs ? "الوظائف" : "تسوّق"; ShopKind k2 = kind; it.action = () => Shops.I.Open(k2);
        }
        interactables.Add(it);
        shopDoors.Add((kind, root.TransformPoint(new Vector3(0, 0, D / 2 + 2f))));
    }

    public class House { public Transform root; public int price; public int id; public Vector3 entrance; }
    public readonly List<House> houses = new List<House>();
    public readonly List<(ShopKind kind, Vector3 door)> shopDoors = new List<(ShopKind, Vector3)>();
    int houseCount;
    public Vector3 dealerSpot; public Quaternion dealerRot;

    void Furn(Transform root, Transform detail, Material m, Vector3 local, Vector3 size, bool collide = true)
    {
        var g = MeshKit.Obj("F", MeshKit.Box(size, 0, true), m, detail, root.TransformPoint(local), true);
        g.transform.rotation = root.rotation;
        if (collide) g.AddComponent<BoxCollider>();
    }

    void Dealer(Transform root, Transform detail, float inner)
    {
        // open-air car showroom with a glass office
        var tiles = Mats.Lit(new Color(.8f, .8f, .78f), .6f);
        MeshKit.Obj("Lot", MeshKit.Box(new Vector3(inner, .05f, inner)), tiles, root, new Vector3(0, CURB + .02f, 0), false);
        var office = MeshKit.Obj("Office", MeshKit.Box(new Vector3(14, 5, 8)), Mats.Glass(new Color(.4f, .55f, .65f, .45f)), root, new Vector3(0, CURB + 2.5f, -inner / 2 + 5));
        office.AddComponent<BoxCollider>();
        var sign = MeshKit.Obj("Sign", MeshKit.Box(new Vector3(12, 1.2f, .2f)), Mats.Emissive(new Color(.1f, .1f, .12f), new Color(.1f, .4f, 1f), null, null, "dealerSign"), root, new Vector3(0, CURB + 5.8f, -inner / 2 + 9));
        Label(sign.transform, "معرض سيارات دجلة", new Vector3(0, 0, .11f), .6f, Color.white);
        dealerSpot = root.TransformPoint(new Vector3(0, CURB, 6)); dealerRot = Quaternion.identity;
        Game.I.dealerDisplay = root.position + new Vector3(0, CURB, 0);
        var it = new Interactable { pos = root.TransformPoint(new Vector3(0, CURB, -inner / 2 + 10.5f)), radius = 3f, label = "شراء سيارة", action = () => Shops.I.Open(ShopKind.CarDealer) };
        interactables.Add(it);
        var keeper = new HumanLook(); keeper.Randomize(new System.Random(77)); keeper.shirt = new Color(.1f, .12f, .2f);
        Game.I.pendingKeepers.Add((it.pos + Vector3.back * .5f, Quaternion.identity, keeper, detail));
        shopDoors.Add((ShopKind.CarDealer, it.pos));
    }

    void Park(Transform root, Transform detail, float inner)
    {
        var grassTex = Mats.Noise(128, new Color(.25f, .42f, .16f), new Color(.36f, .52f, .22f), 18, 4, .3f);
        var grass = Mats.Lit(Color.white, .1f, 0, grassTex, "grass");
        grass.SetTextureScale("_BaseMap", Vector2.one * 6);
        leafMats.Add(grass);
        MeshKit.Obj("Grass", MeshKit.Box(new Vector3(inner, .1f, inner)), grass, root, new Vector3(0, CURB + .03f, 0), false);
        var path = Mats.Lit(new Color(.7f, .64f, .52f), .1f);
        MeshKit.Obj("Path", MeshKit.Box(new Vector3(3, .12f, inner)), path, root, new Vector3(0, CURB + .04f, 0), false);
        MeshKit.Obj("Path", MeshKit.Box(new Vector3(inner, .12f, 3)), path, root, new Vector3(0, CURB + .04f, 0), false);
        // fountain
        var stone = Mats.Lit(new Color(.75f, .72f, .66f), .3f);
        var f = MeshKit.Obj("Fountain", MeshKit.Cylinder(3.5f, .7f, 24), stone, root, new Vector3(0, CURB + .35f, 0));
        f.AddComponent<CapsuleCollider>().radius = 3.5f;
        MeshKit.Obj("Water", MeshKit.Cylinder(3.2f, .05f, 24), Mats.Lit(new Color(.2f, .4f, .55f), .95f), root, new Vector3(0, CURB + .62f, 0), false);
        MeshKit.Obj("Pillar", MeshKit.Cylinder(.3f, 2.2f, 10), stone, root, new Vector3(0, CURB + 1.4f, 0));
        for (int k = 0; k < 14; k++)
        {
            Vector3 p = new Vector3(R(-inner / 2 + 2, inner / 2 - 2), CURB, R(-inner / 2 + 2, inner / 2 - 2));
            if (Mathf.Abs(p.x) < 3 || Mathf.Abs(p.z) < 3 || p.magnitude < 6) continue;
            Tree(detail, root.TransformPoint(p) - root.position + root.position, R(.9f, 1.5f), true, rnd.NextDouble() < .4);
        }
        // benches
        for (int k = 0; k < 4; k++)
        {
            Vector3 dir = Quaternion.Euler(0, 90 * k, 0) * Vector3.forward;
            var b = MeshKit.Obj("Bench", MeshKit.Box(new Vector3(2, .1f, .5f)), Mats.Lit(new Color(.4f, .26f, .15f), .3f), detail, root.position + dir * 8 + Vector3.Cross(dir, Vector3.up) * 2.5f + Vector3.up * (CURB + .5f));
            b.transform.rotation = Quaternion.LookRotation(Vector3.Cross(dir, Vector3.up));
            benches.Add(b.transform);
        }
    }
    public readonly List<Transform> benches = new List<Transform>();

    static Mesh trunkMesh, palmTrunk, leafMesh, frondMesh;
    void Tree(Transform parent, Vector3 worldOrLocal, float s, bool world = false, bool palm = false)
    {
        if (trunkMesh == null)
        {
            trunkMesh = MeshKit.Limb(3f, .12f, .2f, 8);
            palmTrunk = MeshKit.Limb(7f, .16f, .26f, 8);
            leafMesh = MeshKit.Ellipsoid(1.6f, 1.3f, 1.6f, 10, 7);
            frondMesh = MeshKit.Ellipsoid(2.6f, .12f, .45f, 8, 4);
        }
        var bark = Mats.Lit(new Color(.33f, .24f, .17f), .1f);
        Material leaf;
        if (leafMats.Count < 6) { leaf = Mats.Lit(Color.Lerp(new Color(.2f, .4f, .14f), new Color(.32f, .5f, .2f), leafMats.Count / 5f), .15f, 0, null, "leaf" + leafMats.Count); leafMats.Add(leaf); }
        else leaf = leafMats[1 + rnd.Next(5)];
        var t = new GameObject(palm ? "Palm" : "Tree").transform;
        t.SetParent(parent, false);
        t.position = world ? worldOrLocal : parent.TransformPoint(worldOrLocal);
        t.localScale = Vector3.one * s;
        t.rotation = Quaternion.Euler(0, R(0, 360), 0);
        if (palm)
        {
            // Iraqi date palm
            MeshKit.Obj("Trunk", palmTrunk, bark, t, new Vector3(0, 7.1f, 0));
            for (int k = 0; k < 9; k++)
            {
                var fr = MeshKit.Obj("Frond", frondMesh, leaf, t, new Vector3(0, 7.2f, 0));
                fr.transform.localRotation = Quaternion.Euler(0, k * 40, 0) * Quaternion.Euler(0, 0, -25) * Quaternion.Euler(0, 0, 0);
                fr.transform.localPosition += fr.transform.localRotation * new Vector3(2.2f, 0, 0);
            }
        }
        else
        {
            MeshKit.Obj("Trunk", trunkMesh, bark, t, new Vector3(0, 3.1f, 0));
            MeshKit.Obj("Leaves", leafMesh, leaf, t, new Vector3(0, 3.6f, 0));
            MeshKit.Obj("Leaves", leafMesh, leaf, t, new Vector3(.7f, 3.0f, .3f)).transform.localScale = Vector3.one * .7f;
            MeshKit.Obj("Leaves", leafMesh, leaf, t, new Vector3(-.6f, 3.2f, -.4f)).transform.localScale = Vector3.one * .75f;
        }
        var cc = t.gameObject.AddComponent<CapsuleCollider>(); cc.radius = .3f; cc.height = 4; cc.center = Vector3.up * 2;
    }

    void Lamp(Transform parent, Vector3 local, Vector3 toRoad)
    {
        var metal = Mats.Lit(new Color(.18f, .2f, .2f), .5f, .7f);
        var t = new GameObject("Lamp").transform; t.SetParent(parent, false); t.localPosition = local;
        t.rotation = Quaternion.LookRotation(toRoad);
        MeshKit.Obj("Pole", MeshKit.Cylinder(.08f, 6.5f, 8), metal, t, new Vector3(0, 3.25f, 0));
        var arm = MeshKit.Obj("Arm", MeshKit.Box(new Vector3(.08f, .08f, 1.8f)), metal, t, new Vector3(0, 6.4f, .9f));
        MeshKit.Obj("Head", MeshKit.Box(new Vector3(.4f, .12f, .7f)), lampMat, t, new Vector3(0, 6.3f, 1.7f), false);
        var c = t.gameObject.AddComponent<CapsuleCollider>(); c.radius = .12f; c.height = 6.5f; c.center = Vector3.up * 3.25f;
        lamps.Add(t);
    }

    public static Font SignFont;
    void Label(Transform parent, string text, Vector3 local, float size, Color c)
    {
        var go = new GameObject("Label"); go.transform.SetParent(parent, false);
        go.transform.localPosition = local; go.transform.localRotation = Quaternion.Euler(0, 180, 0);
        var tm = go.AddComponent<TextMesh>();
        tm.font = font; tm.text = Arabic.Fix(text); tm.fontSize = 64; tm.characterSize = size * 0.05f;
        tm.anchor = TextAnchor.MiddleCenter; tm.alignment = TextAlignment.Center; tm.color = c;
        go.GetComponent<MeshRenderer>().sharedMaterial = font.material;
    }

    // ---------------- runtime: streaming, LOD, night lights, seasons ----------------
    float streamT;
    int lastSeason = -1;
    void Update()
    {
        UpdateLights();
        var cam = Camera.main; if (!cam) return;
        Vector3 cp = cam.transform.position;
        streamT -= Time.deltaTime;
        if (streamT < 0)
        {
            streamT = .25f;
            for (int i = 0; i < blocks.Count; i++)
            {
                float d = Vector2.Distance(new Vector2(cp.x, cp.z), new Vector2(blockCenters[i].x, blockCenters[i].z));
                bool on = d < 420;
                if (blocks[i].activeSelf != on) blocks[i].SetActive(on);
                bool det = d < 120;
                if (blockDetail[i].activeSelf != det) blockDetail[i].SetActive(det);
            }
            // assign pooled point lights to nearest lamps at night
            float night = Sky.I ? Sky.I.NightFactor : 0;
            lamps.Sort((a, b) => (a.position - cp).sqrMagnitude.CompareTo((b.position - cp).sqrMagnitude));
            for (int i = 0; i < lightPool.Length; i++)
            {
                if (i < lamps.Count && night > .3f)
                {
                    lightPool[i].transform.position = lamps[i].TransformPoint(new Vector3(0, 6.1f, 1.7f));
                    lightPool[i].intensity = 2.2f * night;
                }
                else lightPool[i].intensity = 0;
            }
        }
        if (Sky.I)
        {
            float night = Sky.I.NightFactor;
            Color win = Color.white * Mathf.Lerp(0f, 1.3f, night);
            foreach (var m in windowMats) m.SetColor("_EmissionColor", win);
            lampMat.SetColor("_EmissionColor", new Color(1, .85f, .6f) * 4f * night);
            roadMat.SetFloat("_Smoothness", Mathf.Lerp(.25f, .82f, Sky.I.wet));
            int season = ((Sky.I.day - 1) / 3) % 4;
            if (season != lastSeason)
            {
                lastSeason = season;
                Color[] tint = { new Color(.3f, .55f, .2f), new Color(.38f, .48f, .18f), new Color(.62f, .42f, .14f), new Color(.4f, .45f, .35f) };
                for (int i = 0; i < leafMats.Count; i++)
                {
                    Color c = Color.Lerp(tint[season], tint[season] * .75f, i / 6f);
                    if (leafMats[i].HasProperty("_BaseMap") && leafMats[i].GetTexture("_BaseMap") != null) c = Color.Lerp(Color.white, tint[season] * 2.2f, .5f);
                    leafMats[i].SetColor("_BaseColor", c);
                }
            }
        }
    }

    // ---------- helpers for AI ----------
    public static Vector2Int NearestNode(Vector3 p) => new Vector2Int(Mathf.Clamp(Mathf.RoundToInt(p.x / P), 0, NB), Mathf.Clamp(Mathf.RoundToInt(p.z / P), 0, NB));
    public static bool ValidNode(Vector2Int n) => n.x >= 0 && n.y >= 0 && n.x <= NB && n.y <= NB;
}
