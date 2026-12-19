using System.Collections.Generic;
using UnityEngine;

// Procedural mesh helpers (smooth lathe surfaces, boxes with world-scale UVs, frustums, cylinders).
public static class MeshKit
{
    // Surface of revolution around Y. prof[i] = (y, radius). sx/sz scale the radius per axis.
    public static Mesh Lathe(Vector2[] prof, int seg = 16, float sx = 1, float sz = 1, bool capTop = true, bool capBottom = true)
    {
        var v = new List<Vector3>(); var n = new List<Vector3>(); var uv = new List<Vector2>(); var tri = new List<int>();
        int rings = prof.Length;
        for (int i = 0; i < rings; i++)
        {
            Vector2 a = prof[Mathf.Max(0, i - 1)], b = prof[Mathf.Min(rings - 1, i + 1)];
            float dy = b.x - a.x, dr = b.y - a.y;
            Vector2 pn = new Vector2(dy, -dr).normalized; // (radial, vertical)
            for (int s = 0; s <= seg; s++)
            {
                float ang = s / (float)seg * Mathf.PI * 2f;
                float c = Mathf.Cos(ang), si = Mathf.Sin(ang);
                v.Add(new Vector3(c * prof[i].y * sx, prof[i].x, si * prof[i].y * sz));
                n.Add(new Vector3(c * pn.x / Mathf.Max(sx, 0.01f), pn.y, si * pn.x / Mathf.Max(sz, 0.01f)).normalized);
                uv.Add(new Vector2(s / (float)seg, i / (float)(rings - 1)));
            }
        }
        int row = seg + 1;
        for (int i = 0; i < rings - 1; i++)
            for (int s = 0; s < seg; s++)
            {
                int p0 = i * row + s, p1 = p0 + 1, p2 = p0 + row, p3 = p2 + 1;
                tri.Add(p0); tri.Add(p2); tri.Add(p1);
                tri.Add(p1); tri.Add(p2); tri.Add(p3);
            }
        if (capBottom && prof[0].y > 0.001f) Cap(v, n, uv, tri, prof[0], seg, sx, sz, false);
        if (capTop && prof[rings - 1].y > 0.001f) Cap(v, n, uv, tri, prof[rings - 1], seg, sx, sz, true);
        var m = new Mesh();
        m.SetVertices(v); m.SetNormals(n); m.SetUVs(0, uv); m.SetTriangles(tri, 0);
        m.RecalculateBounds();
        return m;
    }

    static void Cap(List<Vector3> v, List<Vector3> n, List<Vector2> uv, List<int> tri, Vector2 p, int seg, float sx, float sz, bool top)
    {
        int c0 = v.Count;
        Vector3 nn = top ? Vector3.up : Vector3.down;
        v.Add(new Vector3(0, p.x, 0)); n.Add(nn); uv.Add(new Vector2(.5f, .5f));
        for (int s = 0; s <= seg; s++)
        {
            float ang = s / (float)seg * Mathf.PI * 2f;
            v.Add(new Vector3(Mathf.Cos(ang) * p.y * sx, p.x, Mathf.Sin(ang) * p.y * sz)); n.Add(nn);
            uv.Add(new Vector2(.5f + Mathf.Cos(ang) * .5f, .5f + Mathf.Sin(ang) * .5f));
        }
        for (int s = 0; s < seg; s++)
        {
            if (top) { tri.Add(c0); tri.Add(c0 + s + 2); tri.Add(c0 + s + 1); }
            else { tri.Add(c0); tri.Add(c0 + s + 1); tri.Add(c0 + s + 2); }
        }
    }

    public static Mesh Ellipsoid(float rx, float ry, float rz, int seg = 16, int rings = 10)
    {
        var p = new Vector2[rings + 1];
        for (int i = 0; i <= rings; i++)
        {
            float a = -Mathf.PI / 2 + Mathf.PI * i / rings;
            p[i] = new Vector2(Mathf.Sin(a) * ry, Mathf.Max(Mathf.Cos(a), 0.0001f));
        }
        return Lathe(p, seg, rx, rz, false, false);
    }

    // Tapered limb from y=0 down to y=-len, radius r0 -> r1, rounded ends.
    public static Mesh Limb(float len, float r0, float r1, int seg = 12, float sx = 1, float sz = 1)
    {
        var p = new List<Vector2>();
        int cap = 4;
        for (int i = 0; i <= cap; i++)
        {
            float a = Mathf.PI / 2 * i / cap; // bottom cap
            p.Add(new Vector2(-len - Mathf.Cos(a) * r1 * 0.9f + r1 * 0.0f, Mathf.Max(Mathf.Sin(a) * r1, 0.0001f)));
        }
        for (int i = 1; i < 5; i++)
        {
            float t = i / 5f;
            float r = Mathf.Lerp(r1, r0, t) * (1f + Mathf.Sin(t * Mathf.PI) * 0.08f);
            p.Add(new Vector2(-len + len * t, r));
        }
        for (int i = 0; i <= cap; i++)
        {
            float a = Mathf.PI / 2 * i / cap;
            p.Add(new Vector2(Mathf.Sin(a) * r0 * 0.9f, Mathf.Max(Mathf.Cos(a) * r0, 0.0001f)));
        }
        return Lathe(p.ToArray(), seg, sx, sz, false, false);
    }

    public static Mesh Cylinder(float r, float h, int seg = 16)
    {
        return Lathe(new[] { new Vector2(-h / 2, r), new Vector2(-h / 2 + 0.001f, r), new Vector2(h / 2 - 0.001f, r), new Vector2(h / 2, r) }, seg);
    }

    // Box with per-face normals. uvScale > 0 gives world-scale tiling (1 unit = uvScale texture repeats).
    public static void AddBox(List<Vector3> v, List<Vector3> n, List<Vector2> uv, List<int> tri, Vector3 c, Vector3 size, float uvScale, bool skipBottom = true, bool skipTop = false)
    {
        Vector3 h = size * 0.5f;
        AddQuad(v, n, uv, tri, c + new Vector3(0, 0, h.z), Vector3.forward, Vector3.left, Vector3.up, h.x, h.y, uvScale);   // front (+z)
        AddQuad(v, n, uv, tri, c + new Vector3(0, 0, -h.z), Vector3.back, Vector3.right, Vector3.up, h.x, h.y, uvScale);   // back
        AddQuad(v, n, uv, tri, c + new Vector3(h.x, 0, 0), Vector3.right, Vector3.forward, Vector3.up, h.z, h.y, uvScale); // right
        AddQuad(v, n, uv, tri, c + new Vector3(-h.x, 0, 0), Vector3.left, Vector3.back, Vector3.up, h.z, h.y, uvScale);   // left
        if (!skipTop) AddQuad(v, n, uv, tri, c + new Vector3(0, h.y, 0), Vector3.up, Vector3.right, Vector3.forward, h.x, h.z, uvScale);
        if (!skipBottom) AddQuad(v, n, uv, tri, c + new Vector3(0, -h.y, 0), Vector3.down, Vector3.right, Vector3.back, h.x, h.z, uvScale);
    }

    // Quad centred at c with normal nn, right axis r, up axis u, half sizes hr/hu.
    public static void AddQuad(List<Vector3> v, List<Vector3> n, List<Vector2> uv, List<int> tri, Vector3 c, Vector3 nn, Vector3 r, Vector3 u, float hr, float hu, float uvScale)
    {
        int i = v.Count;
        v.Add(c - r * hr - u * hu); v.Add(c + r * hr - u * hu); v.Add(c + r * hr + u * hu); v.Add(c - r * hr + u * hu);
        for (int k = 0; k < 4; k++) n.Add(nn);
        float su = uvScale > 0 ? hr * 2 * uvScale : 1, sv = uvScale > 0 ? hu * 2 * uvScale : 1;
        uv.Add(new Vector2(0, 0)); uv.Add(new Vector2(su, 0)); uv.Add(new Vector2(su, sv)); uv.Add(new Vector2(0, sv));
        tri.Add(i); tri.Add(i + 2); tri.Add(i + 1); tri.Add(i); tri.Add(i + 3); tri.Add(i + 2);
    }

    public static Mesh Box(Vector3 size, float uvScale = 0, bool bottom = false)
    {
        var v = new List<Vector3>(); var n = new List<Vector3>(); var uv = new List<Vector2>(); var t = new List<int>();
        AddBox(v, n, uv, t, Vector3.zero, size, uvScale, !bottom);
        return Build(v, n, uv, t);
    }

    // Frustum (bottom size b, top size t, height h, top shifted along z by dz) - used for car cabins/roofs.
    public static Mesh Frustum(Vector2 b, Vector2 tp, float h, float dz)
    {
        Vector3[] c =
        {
            new Vector3(-b.x/2,0,-b.y/2), new Vector3(b.x/2,0,-b.y/2), new Vector3(b.x/2,0,b.y/2), new Vector3(-b.x/2,0,b.y/2),
            new Vector3(-tp.x/2,h,-tp.y/2+dz), new Vector3(tp.x/2,h,-tp.y/2+dz), new Vector3(tp.x/2,h,tp.y/2+dz), new Vector3(-tp.x/2,h,tp.y/2+dz)
        };
        int[][] faces = { new[] { 0, 1, 5, 4 }, new[] { 1, 2, 6, 5 }, new[] { 2, 3, 7, 6 }, new[] { 3, 0, 4, 7 }, new[] { 4, 5, 6, 7 } };
        var v = new List<Vector3>(); var n = new List<Vector3>(); var uv = new List<Vector2>(); var t = new List<int>();
        foreach (var f in faces)
        {
            int i = v.Count;
            Vector3 nn = Vector3.Cross(c[f[2]] - c[f[0]], c[f[1]] - c[f[0]]).normalized;
            for (int k = 0; k < 4; k++) { v.Add(c[f[k]]); n.Add(nn); }
            uv.Add(new Vector2(0, 0)); uv.Add(new Vector2(1, 0)); uv.Add(new Vector2(1, 1)); uv.Add(new Vector2(0, 1));
            t.Add(i); t.Add(i + 2); t.Add(i + 1); t.Add(i); t.Add(i + 3); t.Add(i + 2);
        }
        return Build(v, n, uv, t);
    }

    public static Mesh Build(List<Vector3> v, List<Vector3> n, List<Vector2> uv, List<int> t)
    {
        var m = new Mesh();
        if (v.Count > 65000) m.indexFormat = UnityEngine.Rendering.IndexFormat.UInt32;
        m.SetVertices(v); m.SetNormals(n); m.SetUVs(0, uv); m.SetTriangles(t, 0);
        m.RecalculateBounds();
        m.RecalculateTangents();
        return m;
    }

    public static GameObject Obj(string name, Mesh mesh, Material mat, Transform parent, Vector3 localPos, bool shadows = true)
    {
        var go = new GameObject(name);
        go.transform.SetParent(parent, false);
        go.transform.localPosition = localPos;
        go.AddComponent<MeshFilter>().sharedMesh = mesh;
        var r = go.AddComponent<MeshRenderer>();
        r.sharedMaterial = mat;
        r.shadowCastingMode = shadows ? UnityEngine.Rendering.ShadowCastingMode.On : UnityEngine.Rendering.ShadowCastingMode.Off;
        return go;
    }
}
