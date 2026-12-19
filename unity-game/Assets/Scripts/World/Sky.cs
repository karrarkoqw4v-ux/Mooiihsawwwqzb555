using UnityEngine;

public enum Weather { Clear, Cloudy, Rain, Fog, Storm }

// Day/night cycle, sun & moon, ambient light, fog, rain, wind, lightning and seasons.
public class Sky : MonoBehaviour
{
    public static Sky I;
    public float hour = 9f;              // 0..24
    public int day = 1;
    public float minutesPerRealSecond = 1f;
    public Weather weather = Weather.Clear;
    public Vector3 wind = new Vector3(1, 0, 0.3f);
    public float wet;                    // 0..1 surface wetness
    public float NightFactor { get; private set; }
    public string Season => new[] { "الربيع", "الصيف", "الخريف", "الشتاء" }[((day - 1) / 3) % 4];

    Light sun, moon;
    Material sky;
    ParticleSystem rain;
    float weatherTimer = 240, flash, nextBolt = 5;
    float fogTarget, cloudTarget, rainTarget;
    AudioSource rainAudio;

    public System.Action<float> OnNight; // night factor broadcast

    void Awake()
    {
        I = this;
        var sgo = new GameObject("Sun"); sgo.transform.SetParent(transform);
        sun = sgo.AddComponent<Light>(); sun.type = LightType.Directional; sun.shadows = LightShadows.Soft;
        sun.shadowStrength = 0.85f; sun.shadowBias = 0.05f; sun.shadowNormalBias = 0.4f;
        var mgo = new GameObject("Moon"); mgo.transform.SetParent(transform);
        moon = mgo.AddComponent<Light>(); moon.type = LightType.Directional; moon.shadows = LightShadows.None;
        moon.color = new Color(.55f, .65f, 1f);
        RenderSettings.sun = sun;

        sky = new Material(Mats.Sky());
        RenderSettings.skybox = sky;
        RenderSettings.ambientMode = UnityEngine.Rendering.AmbientMode.Trilight;
        RenderSettings.fog = true; RenderSettings.fogMode = FogMode.Exponential;

        BuildRain();
    }

    void BuildRain()
    {
        var go = new GameObject("Rain"); go.transform.SetParent(transform);
        rain = go.AddComponent<ParticleSystem>();
        rain.Stop(true, ParticleSystemStopBehavior.StopEmittingAndClear);
        var main = rain.main;
        main.loop = true; main.startLifetime = 1.2f; main.startSpeed = 22f; main.startSize = 0.05f;
        main.maxParticles = 4000; main.simulationSpace = ParticleSystemSimulationSpace.World;
        main.startColor = new Color(.75f, .8f, .9f, .45f);
        var shape = rain.shape; shape.shapeType = ParticleSystemShapeType.Box; shape.scale = new Vector3(50, 1, 50);
        go.transform.rotation = Quaternion.Euler(90, 0, 0);
        var em = rain.emission; em.rateOverTime = 0;
        var r = go.GetComponent<ParticleSystemRenderer>();
        r.renderMode = ParticleSystemRenderMode.Stretch; r.velocityScale = 0.06f; r.lengthScale = 1.5f;
        r.sharedMaterial = Mats.Particle(Mats.Dot(16));
        rain.Play();

        rainAudio = go.AddComponent<AudioSource>();
        rainAudio.clip = Sfx.Noise(2f, 0.35f, true); rainAudio.loop = true; rainAudio.volume = 0; rainAudio.Play();
    }

    public void SetWeather(Weather w)
    {
        weather = w; weatherTimer = Random.Range(180, 400);
        switch (w)
        {
            case Weather.Clear: fogTarget = .0018f; cloudTarget = 0; rainTarget = 0; break;
            case Weather.Cloudy: fogTarget = .003f; cloudTarget = .6f; rainTarget = 0; break;
            case Weather.Rain: fogTarget = .006f; cloudTarget = .85f; rainTarget = 1800; break;
            case Weather.Fog: fogTarget = .028f; cloudTarget = .5f; rainTarget = 0; break;
            case Weather.Storm: fogTarget = .009f; cloudTarget = 1; rainTarget = 3800; break;
        }
        wind = Quaternion.Euler(0, Random.Range(0, 360), 0) * Vector3.forward * (w == Weather.Storm ? 9 : w == Weather.Rain ? 4 : 1.5f);
    }

    public string WeatherName => new[] { "صحو", "غائم", "ممطر", "ضباب", "عاصفة" }[(int)weather];

    float cloud, fog = .002f;

    void Update()
    {
        float dt = Time.deltaTime;
        hour += dt * minutesPerRealSecond / 60f;
        if (hour >= 24) { hour -= 24; day++; }
        weatherTimer -= dt;
        if (weatherTimer < 0)
        {
            float rr = Random.value;
            SetWeather(rr < .45f ? Weather.Clear : rr < .65f ? Weather.Cloudy : rr < .82f ? Weather.Rain : rr < .92f ? Weather.Fog : Weather.Storm);
        }

        cloud = Mathf.MoveTowards(cloud, cloudTarget, dt * .05f);
        fog = Mathf.MoveTowards(fog, fogTarget, dt * .002f);
        var em = rain.emission;
        float rate = Mathf.MoveTowards(em.rateOverTime.constant, rainTarget, dt * 600);
        em.rateOverTime = rate;
        wet = Mathf.MoveTowards(wet, rate > 100 ? 1 : 0, dt * (rate > 100 ? .05f : .01f));
        var vel = rain.velocityOverLifetime; vel.enabled = true; vel.space = ParticleSystemSimulationSpace.World;
        vel.x = wind.x; vel.y = 0; vel.z = wind.z;
        rainAudio.volume = Mathf.Clamp01(rate / 3000f) * .8f;

        var cam = Camera.main;
        if (cam) rain.transform.position = cam.transform.position + Vector3.up * 18 + cam.transform.forward * 8;

        // Sun path: rises at 6, sets at 18 (season shifts a bit)
        float season = ((day - 1) / 3) % 4;
        float t = (hour - 6f) / 12f;
        float elev = Mathf.Sin(t * Mathf.PI) * (season == 1 ? 75 : season == 3 ? 45 : 60);
        float az = Mathf.Lerp(-100, 100, t);
        sun.transform.rotation = Quaternion.Euler(Mathf.Max(elev, -10), az, 0);
        float day01 = Mathf.Clamp01((elev + 6) / 20f);
        NightFactor = 1 - day01;
        float gray = cloud;
        Color noon = new Color(1f, .96f, .88f), dusk = new Color(1f, .55f, .3f);
        sun.color = Color.Lerp(dusk, noon, Mathf.Clamp01(elev / 35f));
        sun.intensity = day01 * Mathf.Lerp(1.35f, .35f, gray);
        sun.enabled = day01 > 0.01f;
        sun.shadowStrength = Mathf.Lerp(.85f, .35f, gray);

        moon.transform.rotation = Quaternion.Euler(Mathf.Max(-elev, 15), az + 180, 0);
        moon.intensity = NightFactor * .22f * (1 - gray * .6f);
        moon.enabled = NightFactor > 0.05f;

        Color skyDay = Color.Lerp(new Color(.45f, .62f, .85f), new Color(.55f, .58f, .62f), gray);
        Color skyNight = new Color(.05f, .07f, .14f);
        Color sky0 = Color.Lerp(skyDay, skyNight, NightFactor);
        RenderSettings.ambientSkyColor = sky0 * 1.1f;
        RenderSettings.ambientEquatorColor = Color.Lerp(Color.Lerp(new Color(.62f, .6f, .56f), new Color(.5f, .5f, .52f), gray), new Color(.08f, .09f, .14f), NightFactor);
        RenderSettings.ambientGroundColor = Color.Lerp(new Color(.32f, .29f, .25f), new Color(.04f, .04f, .06f), NightFactor);
        RenderSettings.fogColor = Color.Lerp(Color.Lerp(new Color(.72f, .78f, .85f), new Color(.62f, .64f, .67f), gray), new Color(.06f, .07f, .11f), NightFactor);
        RenderSettings.fogDensity = fog;

        sky.SetFloat("_AtmosphereThickness", Mathf.Lerp(1f, 2.2f, gray));
        sky.SetFloat("_Exposure", Mathf.Lerp(Mathf.Lerp(1.3f, .55f, gray), .12f, NightFactor) + flash * 3);
        sky.SetColor("_SkyTint", Color.Lerp(new Color(.5f, .5f, .5f), new Color(.35f, .35f, .37f), gray));
        sky.SetColor("_GroundColor", RenderSettings.fogColor);

        // Lightning
        if (weather == Weather.Storm)
        {
            nextBolt -= dt;
            if (nextBolt < 0) { flash = 1; nextBolt = Random.Range(4f, 12f); Sfx.Play(Sfx.Thunder(), cam ? cam.transform.position : Vector3.zero, 1f, 0.6f); }
        }
        flash = Mathf.MoveTowards(flash, 0, dt * 3);
        if (flash > 0) { moon.intensity += flash * 1.5f; moon.enabled = true; }

        OnNight?.Invoke(NightFactor);
    }

    public string Clock => $"{(int)hour:00}:{(int)((hour % 1) * 60):00}";
}
