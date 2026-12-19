using System.Collections.Generic;
using UnityEngine;

// Material factory. Base materials (URP Lit / Unlit / Particles) are created as assets in
// Assets/Resources/Base by the editor build script so their shaders are included in the player.
public static class Mats
{
    static Material lit, litEmissive, litTransparent, unlit, particle, skybox;
    static readonly Dictionary<string, Material> cache = new Dictionary<string, Material>();

    static Material Base(ref Material m, string name)
    {
        if (m == null)
        {
            m = Resources.Load<Material>("Base/" + name);
            if (m == null)
            {
                // Editor fallback (play mode without running the build script first)
                string sh = name == "Unlit" ? "Universal Render Pipeline/Unlit" : name == "Particle" ? "Universal Render Pipeline/Particles/Unlit" : name == "Sky" ? "Skybox/Procedural" : "Universal Render Pipeline/Lit";
                var s = Shader.Find(sh);
                if (s == null) s = Shader.Find("Standard");
                m = new Material(s);
                if (name == "LitEmissive") m.EnableKeyword("_EMISSION");
            }
        }
        return m;
    }

    public static Material Lit(Color c, float smooth = 0.2f, float metal = 0f, Texture tex = null, string key = null)
    {
        key = key ?? ("L" + ColorUtility.ToHtmlStringRGBA(c) + smooth.ToString("0.00") + metal.ToString("0.00") + (tex ? tex.GetInstanceID().ToString() : ""));
        if (cache.TryGetValue(key, out var m)) return m;
        m = new Material(Base(ref lit, "Lit"));
        m.SetColor("_BaseColor", c); m.color = c;
        m.SetFloat("_Smoothness", smooth); m.SetFloat("_Metallic", metal);
        if (tex) { m.SetTexture("_BaseMap", tex); m.mainTexture = tex; }
        cache[key] = m;
        return m;
    }

    public static Material Emissive(Color c, Color emission, Texture tex = null, Texture emTex = null, string key = null)
    {
        key = key ?? ("E" + ColorUtility.ToHtmlStringRGBA(c) + ColorUtility.ToHtmlStringRGBA(emission) + (tex ? tex.GetInstanceID().ToString() : ""));
        if (cache.TryGetValue(key, out var m)) return m;
        m = new Material(Base(ref litEmissive, "LitEmissive"));
        m.SetColor("_BaseColor", c);
        if (tex) m.SetTexture("_BaseMap", tex);
        if (emTex) m.SetTexture("_EmissionMap", emTex);
        m.SetColor("_EmissionColor", emission);
        m.EnableKeyword("_EMISSION");
        m.globalIlluminationFlags = MaterialGlobalIlluminationFlags.None;
        cache[key] = m;
        return m;
    }

    public static Material Glass(Color c)
    {
        string key = "G" + ColorUtility.ToHtmlStringRGBA(c);
        if (cache.TryGetValue(key, out var m)) return m;
        m = new Material(Base(ref litTransparent, "LitTransparent"));
        m.SetColor("_BaseColor", c);
        m.SetFloat("_Smoothness", 0.95f);
        cache[key] = m;
        return m;
    }

    public static Material Unlit(Color c)
    {
        string key = "U" + ColorUtility.ToHtmlStringRGBA(c);
        if (cache.TryGetValue(key, out var m)) return m;
        m = new Material(Base(ref unlit, "Unlit"));
        m.SetColor("_BaseColor", c);
        cache[key] = m;
        return m;
    }

    public static Material Particle(Texture tex)
    {
        var m = new Material(Base(ref particle, "Particle"));
        if (tex) m.SetTexture("_BaseMap", tex);
        return m;
    }

    public static Material Sky() => Base(ref skybox, "Sky");

    // ---------- procedural textures ----------
    public static Texture2D Noise(int size, Color a, Color b, float scale, int seed, float speck = 0)
    {
        var t = new Texture2D(size, size, TextureFormat.RGBA32, true);
        var px = new Color[size * size];
        var r = new System.Random(seed);
        float ox = (float)r.NextDouble() * 100, oy = (float)r.NextDouble() * 100;
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++)
            {
                float u = x / (float)size, v = y / (float)size;
                float nse = TileNoise(u, v, scale, ox, oy) * 0.6f + TileNoise(u, v, scale * 4, ox, oy) * 0.4f;
                Color c = Color.Lerp(a, b, nse);
                if (speck > 0 && r.NextDouble() < speck) c *= 0.75f + (float)r.NextDouble() * 0.5f;
                c.a = 1;
                px[y * size + x] = c;
            }
        t.SetPixels(px); t.Apply(true);
        t.wrapMode = TextureWrapMode.Repeat; t.filterMode = FilterMode.Trilinear; t.anisoLevel = 4;
        return t;
    }

    // Seamless 2D noise built from periodic Perlin sampling.
    static float TileNoise(float u, float v, float s, float ox, float oy)
    {
        float a = Mathf.PerlinNoise(ox + u * s, oy + v * s);
        float b = Mathf.PerlinNoise(ox + (u - 1) * s, oy + v * s);
        float c = Mathf.PerlinNoise(ox + u * s, oy + (v - 1) * s);
        float d = Mathf.PerlinNoise(ox + (u - 1) * s, oy + (v - 1) * s);
        return Mathf.Lerp(Mathf.Lerp(a, b, u), Mathf.Lerp(c, d, u), v);
    }

    // Facade: one texture tile = one floor (3.2 m) x one bay (3 m). Returns albedo + emission (lit windows).
    public static void Facade(Color wall, Color frame, Color glass, int seed, out Texture2D albedo, out Texture2D emission, bool shopFront = false)
    {
        int W = 128, H = 128;
        albedo = new Texture2D(W, H, TextureFormat.RGBA32, true);
        emission = new Texture2D(W, H, TextureFormat.RGBA32, true);
        var r = new System.Random(seed);
        var a = new Color[W * H]; var e = new Color[W * H];
        bool lit = r.NextDouble() < 0.55;
        Color warm = Color.Lerp(new Color(1f, .78f, .45f), new Color(.75f, .85f, 1f), (float)r.NextDouble() * .4f);
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++)
            {
                float u = x / (float)W, v = y / (float)H;
                Color c = wall * (0.92f + Mathf.PerlinNoise(x * .15f + seed, y * .15f) * .16f);
                Color em = Color.black;
                bool win = u > .18f && u < .82f && v > .28f && v < .86f;
                bool fr = u > .15f && u < .85f && v > .25f && v < .89f;
                bool sill = u > .13f && u < .87f && v > .22f && v < .26f;
                if (fr) c = frame;
                if (sill) c = frame * 1.15f;
                if (win)
                {
                    float refl = Mathf.Clamp01((u - .18f) / .64f * .5f + (v - .28f) * .6f);
                    c = Color.Lerp(glass, glass * 1.6f, refl * .6f);
                    if (u > .49f && u < .51f) c = frame;
                    if (lit) em = warm * (0.8f + (float)r.NextDouble() * 0.05f);
                }
                c.a = 1; em.a = 1;
                a[y * W + x] = c; e[y * W + x] = em;
            }
        albedo.SetPixels(a); albedo.Apply(true); emission.SetPixels(e); emission.Apply(true);
        albedo.wrapMode = emission.wrapMode = TextureWrapMode.Repeat;
        albedo.anisoLevel = 4;
    }

    public static Texture2D Road(int seed)
    {
        // asphalt with centre dashed yellow line and white edge lines. U across the road (0..1), V along (tiles every 6 m)
        int W = 256, H = 128;
        var t = new Texture2D(W, H, TextureFormat.RGBA32, true);
        var px = new Color[W * H];
        var r = new System.Random(seed);
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++)
            {
                float u = x / (float)W, v = y / (float)H;
                float g = .17f + Mathf.PerlinNoise(x * .3f, y * .3f) * .06f + (float)r.NextDouble() * .03f;
                Color c = new Color(g, g, g * 1.04f);
                if (Mathf.Abs(u - .5f) < .008f && v < .55f) c = new Color(.85f, .7f, .2f);
                if (Mathf.Abs(u - .04f) < .006f || Mathf.Abs(u - .96f) < .006f) c = new Color(.82f, .82f, .8f);
                c.a = 1; px[y * W + x] = c;
            }
        t.SetPixels(px); t.Apply(true); t.wrapMode = TextureWrapMode.Repeat; t.anisoLevel = 8;
        return t;
    }

    public static Texture2D Stripes(int w, int h, Color a, Color b, int count, bool vertical)
    {
        var t = new Texture2D(w, h, TextureFormat.RGBA32, true);
        var px = new Color[w * h];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
            {
                int k = vertical ? x * count / w : y * count / h;
                px[y * w + x] = k % 2 == 0 ? a : b;
            }
        t.SetPixels(px); t.Apply(true); t.wrapMode = TextureWrapMode.Repeat;
        return t;
    }

    public static Texture2D Dot(int size)
    {
        var t = new Texture2D(size, size, TextureFormat.RGBA32, false);
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++)
            {
                float d = Vector2.Distance(new Vector2(x, y), new Vector2(size / 2f, size / 2f)) / (size / 2f);
                float a = Mathf.Clamp01(1 - d); a *= a;
                t.SetPixel(x, y, new Color(1, 1, 1, a));
            }
        t.Apply();
        return t;
    }
}
