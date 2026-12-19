using UnityEngine;

// Procedurally synthesised sound effects and ambient music (no external audio files needed).
public static class Sfx
{
    const int SR = 22050;
    static AudioClip thunder, crash, horn, coin, engine, step, music;

    public static AudioClip Noise(float sec, float amp, bool loop)
    {
        int n = (int)(SR * sec);
        var d = new float[n];
        float lp = 0;
        for (int i = 0; i < n; i++)
        {
            float w = Random.value * 2 - 1;
            lp += (w - lp) * 0.25f;
            float fade = loop ? Mathf.Min(1, Mathf.Min(i, n - i) / (SR * 0.05f)) : 1;
            d[i] = lp * amp * fade;
        }
        var c = AudioClip.Create("noise", n, 1, SR, false); c.SetData(d, 0); return c;
    }

    public static AudioClip Thunder()
    {
        if (thunder) return thunder;
        int n = SR * 3; var d = new float[n]; float lp = 0;
        for (int i = 0; i < n; i++)
        {
            float t = i / (float)SR;
            lp += ((Random.value * 2 - 1) - lp) * 0.04f;
            d[i] = lp * 3f * Mathf.Exp(-t * 1.3f) * (1 + 0.5f * Mathf.Sin(t * 9));
        }
        thunder = AudioClip.Create("thunder", n, 1, SR, false); thunder.SetData(d, 0); return thunder;
    }

    public static AudioClip Crash()
    {
        if (crash) return crash;
        int n = SR / 2; var d = new float[n];
        for (int i = 0; i < n; i++) { float t = i / (float)SR; d[i] = (Random.value * 2 - 1) * Mathf.Exp(-t * 9) * 0.8f; }
        crash = AudioClip.Create("crash", n, 1, SR, false); crash.SetData(d, 0); return crash;
    }

    public static AudioClip Horn()
    {
        if (horn) return horn;
        int n = SR / 2; var d = new float[n];
        for (int i = 0; i < n; i++)
        {
            float t = i / (float)SR;
            float s = Mathf.Sign(Mathf.Sin(t * 2 * Mathf.PI * 420)) * .5f + Mathf.Sign(Mathf.Sin(t * 2 * Mathf.PI * 530)) * .5f;
            d[i] = s * .25f * Mathf.Min(1, (n - i) / 800f);
        }
        horn = AudioClip.Create("horn", n, 1, SR, false); horn.SetData(d, 0); return horn;
    }

    public static AudioClip Coin()
    {
        if (coin) return coin;
        int n = SR / 4; var d = new float[n];
        for (int i = 0; i < n; i++) { float t = i / (float)SR; float f = t < .08f ? 990 : 1320; d[i] = Mathf.Sin(t * 2 * Mathf.PI * f) * .3f * Mathf.Exp(-t * 10); }
        coin = AudioClip.Create("coin", n, 1, SR, false); coin.SetData(d, 0); return coin;
    }

    public static AudioClip Step()
    {
        if (step) return step;
        int n = SR / 12; var d = new float[n]; float lp = 0;
        for (int i = 0; i < n; i++) { lp += ((Random.value * 2 - 1) - lp) * .3f; d[i] = lp * Mathf.Exp(-i / (float)n * 6) * .5f; }
        step = AudioClip.Create("step", n, 1, SR, false); step.SetData(d, 0); return step;
    }

    // Looping engine tone; pitch is modulated by the car according to RPM.
    public static AudioClip Engine()
    {
        if (engine) return engine;
        int n = SR / 2; var d = new float[n];
        for (int i = 0; i < n; i++)
        {
            float t = i / (float)SR;
            float f = 60;
            d[i] = (Mathf.Sin(t * 2 * Mathf.PI * f) * .5f + Mathf.Sin(t * 2 * Mathf.PI * f * 2) * .25f + (Mathf.Repeat(t * f * 3, 1) - .5f) * .3f) * .35f;
        }
        engine = AudioClip.Create("engine", n, 1, SR, false); engine.SetData(d, 0); return engine;
    }

    // Short ambient oud-like loop in maqam Hijaz.
    public static AudioClip Music()
    {
        if (music) return music;
        float[] scale = { 293.66f, 311.13f, 369.99f, 392f, 440f, 466.16f, 523.25f, 587.33f };
        int[] seq = { 0, 1, 2, 3, 4, 3, 2, 1, 0, 2, 4, 5, 4, 2, 1, 0, 4, 5, 6, 7, 6, 5, 4, 2, 3, 2, 1, 0, 1, 2, 1, 0 };
        float noteLen = .42f;
        int n = (int)(SR * noteLen * seq.Length);
        var d = new float[n];
        for (int k = 0; k < seq.Length; k++)
        {
            float f = scale[seq[k]] * .5f;
            int s0 = (int)(k * noteLen * SR);
            int len = (int)(noteLen * SR * 1.6f);
            for (int i = 0; i < len && s0 + i < n; i++)
            {
                float t = i / (float)SR;
                float env = Mathf.Exp(-t * 4.5f) * Mathf.Min(1, i / 60f);
                float v = Mathf.Sin(t * 2 * Mathf.PI * f) + .5f * Mathf.Sin(t * 4 * Mathf.PI * f) + .25f * Mathf.Sin(t * 6 * Mathf.PI * f);
                d[s0 + i] += v * env * .12f;
            }
            // drone
        }
        for (int i = 0; i < n; i++) d[i] += Mathf.Sin(i / (float)SR * 2 * Mathf.PI * 73.4f) * .04f;
        music = AudioClip.Create("music", n, 1, SR, false); music.SetData(d, 0); return music;
    }

    public static void Play(AudioClip c, Vector3 pos, float vol = 1, float spatial = 1)
    {
        var go = new GameObject("sfx");
        go.transform.position = pos;
        var a = go.AddComponent<AudioSource>();
        a.clip = c; a.volume = vol; a.spatialBlend = spatial; a.minDistance = 4; a.maxDistance = 120;
        a.Play();
        Object.Destroy(go, c.length + 0.1f);
    }
}
