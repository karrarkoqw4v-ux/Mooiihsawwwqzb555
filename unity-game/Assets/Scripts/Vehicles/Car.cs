using UnityEngine;

[System.Serializable]
public class CarSpec
{
    public string name; public int price; public float length = 4.4f, width = 1.8f, height = 1.45f;
    public float mass = 1300, torque = 1900, maxSpeed = 46, cabinLen = .5f;
    public bool taxi;
    public static readonly CarSpec[] All =
    {
        new CarSpec{ name="سيدان", price=9000, length=4.5f, width=1.8f, height=1.42f, mass=1300, torque=1700, maxSpeed=44 },
        new CarSpec{ name="تكسي", price=7000, length=4.5f, width=1.8f, height=1.45f, mass=1300, torque=1600, maxSpeed=42, taxi=true },
        new CarSpec{ name="دفع رباعي", price=18000, length=4.8f, width=1.95f, height=1.8f, mass=1900, torque=2600, maxSpeed=46, cabinLen=.6f },
        new CarSpec{ name="رياضية", price=42000, length=4.4f, width=1.9f, height=1.2f, mass=1350, torque=3200, maxSpeed=70, cabinLen=.42f },
        new CarSpec{ name="بيك أب", price=12000, length=5.1f, width=1.9f, height=1.75f, mass=1800, torque=2300, maxSpeed=40, cabinLen=.38f },
    };
}

// Physically simulated car: Rigidbody + 4 WheelColliders (suspension, friction), engine torque curve,
// brakes, handbrake, speed-sensitive steering, anti-roll, lights at night, collision damage and sound.
public class Car : MonoBehaviour
{
    public CarSpec spec; public Color color;
    public float throttle, steer, brake; public bool handbrake;
    public bool playerControlled, owned, ai;
    public float health = 100;
    public Human driver;
    public Rigidbody rb;
    public int specIndex;
    WheelCollider[] wc = new WheelCollider[4];
    Transform[] wv = new Transform[4];
    Material bodyMat, tailMat, headMat;
    Light[] heads = new Light[2];
    AudioSource engine;
    Transform smoke;
    ParticleSystem smokePs;
    public Transform seat;
    public float Speed => rb ? rb.linearVelocity.magnitude : 0;
    public float ForwardSpeed => rb ? Vector3.Dot(rb.linearVelocity, transform.forward) : 0;

    public static Car Spawn(int specIdx, Color c, Vector3 pos, Quaternion rot)
    {
        var go = new GameObject("Car_" + CarSpec.All[specIdx].name);
        go.transform.SetPositionAndRotation(pos + Vector3.up * .3f, rot);
        var car = go.AddComponent<Car>();
        car.specIndex = specIdx; car.spec = CarSpec.All[specIdx]; car.color = c;
        car.Build();
        return car;
    }

    void Build()
    {
        var s = spec;
        gameObject.layer = 0;
        rb = gameObject.AddComponent<Rigidbody>();
        rb.mass = s.mass; rb.linearDamping = .02f; rb.angularDamping = .3f;
        rb.interpolation = RigidbodyInterpolation.Interpolate;
        rb.collisionDetectionMode = CollisionDetectionMode.ContinuousDynamic;
        rb.centerOfMass = new Vector3(0, .35f, .1f);

        bodyMat = Mats.Lit(color, .82f, .45f, null, null);
        var glass = Mats.Glass(new Color(.08f, .1f, .12f, .55f));
        var black = Mats.Lit(new Color(.05f, .05f, .05f), .3f);
        var chrome = Mats.Lit(new Color(.8f, .8f, .82f), .9f, 1);
        headMat = Mats.Emissive(new Color(.9f, .9f, .85f), Color.black, null, null, "head" + GetInstanceID());
        tailMat = Mats.Emissive(new Color(.5f, .02f, .02f), new Color(.5f, 0, 0), null, null, "tail" + GetInstanceID());

        float L = s.length, W = s.width, H = s.height;
        var vis = new GameObject("Visual").transform; vis.SetParent(transform, false);
        // lower body with rounded front/back (frustum = slanted bonnet + boot)
        float bodyH = H * .45f, base0 = .32f;
        MeshKit.Obj("Body", MeshKit.Box(new Vector3(W, bodyH * .6f, L * .96f)), bodyMat, vis, new Vector3(0, base0 + bodyH * .3f, 0));
        var upper = MeshKit.Obj("BodyTop", MeshKit.Frustum(new Vector2(W, L * .96f), new Vector2(W * .97f, L * .9f), bodyH * .4f, 0), bodyMat, vis, new Vector3(0, base0 + bodyH * .6f, 0));
        // cabin (glass) + roof
        float cabL = L * s.cabinLen, cabH = H - base0 - bodyH;
        float cabZ = s.name == "بيك أب" ? L * .12f : -L * .04f;
        MeshKit.Obj("Cabin", MeshKit.Frustum(new Vector2(W * .9f, cabL * 1.15f), new Vector2(W * .78f, cabL * .7f), cabH * .92f, -cabL * .05f), glass, vis, new Vector3(0, base0 + bodyH, cabZ), false);
        MeshKit.Obj("Roof", MeshKit.Box(new Vector3(W * .78f, .05f, cabL * .7f)), bodyMat, vis, new Vector3(0, base0 + bodyH + cabH * .92f, cabZ - cabL * .05f));
        // pillars
        for (int i = -1; i <= 1; i += 2)
            MeshKit.Obj("Pillar", MeshKit.Box(new Vector3(.06f, cabH * .9f, .08f)), bodyMat, vis, new Vector3(i * W * .42f, base0 + bodyH + cabH * .45f, cabZ)).transform.localRotation = Quaternion.Euler(0, 0, -i * 6);
        if (s.name == "بيك أب")
        {
            MeshKit.Obj("Bed", MeshKit.Box(new Vector3(W, .5f, L * .38f)), bodyMat, vis, new Vector3(0, base0 + bodyH + .1f, -L * .29f)).GetComponent<Renderer>().sharedMaterial = black;
        }
        // bumpers, grille, lights, mirrors
        MeshKit.Obj("BumperF", MeshKit.Box(new Vector3(W * 1.01f, .2f, .18f)), black, vis, new Vector3(0, base0 + .05f, L / 2 - .02f));
        MeshKit.Obj("BumperR", MeshKit.Box(new Vector3(W * 1.01f, .2f, .18f)), black, vis, new Vector3(0, base0 + .05f, -L / 2 + .02f));
        MeshKit.Obj("Grille", MeshKit.Box(new Vector3(W * .5f, .14f, .04f)), chrome, vis, new Vector3(0, base0 + bodyH * .45f, L * .48f + .01f));
        for (int i = -1; i <= 1; i += 2)
        {
            MeshKit.Obj("HeadL", MeshKit.Box(new Vector3(W * .2f, .1f, .05f)), headMat, vis, new Vector3(i * W * .36f, base0 + bodyH * .5f, L * .48f + .01f), false);
            MeshKit.Obj("TailL", MeshKit.Box(new Vector3(W * .2f, .1f, .05f)), tailMat, vis, new Vector3(i * W * .38f, base0 + bodyH * .55f, -L * .48f - .01f), false);
            MeshKit.Obj("Mirror", MeshKit.Box(new Vector3(.18f, .1f, .08f)), bodyMat, vis, new Vector3(i * (W / 2 + .07f), base0 + bodyH + .08f, cabZ + cabL * .5f));
            MeshKit.Obj("Handle", MeshKit.Box(new Vector3(.02f, .03f, .15f)), chrome, vis, new Vector3(i * (W / 2 + .005f), base0 + bodyH * .7f, 0), false);
            var hl = new GameObject("Headlight").AddComponent<Light>();
            hl.transform.SetParent(transform, false); hl.transform.localPosition = new Vector3(i * W * .36f, base0 + bodyH * .5f, L * .5f + .1f);
            hl.transform.localRotation = Quaternion.Euler(8, 0, 0);
            hl.type = LightType.Spot; hl.range = 35; hl.spotAngle = 60; hl.intensity = 0; hl.color = new Color(1, .95f, .85f); hl.enabled = false;
            heads[i < 0 ? 0 : 1] = hl;
        }
        if (s.taxi)
        {
            // Iraqi taxi: white body with orange panels + roof sign
            MeshKit.Obj("TaxiStripe", MeshKit.Box(new Vector3(W * 1.005f, .12f, L * .9f)), Mats.Lit(new Color(1f, .5f, .05f), .6f), vis, new Vector3(0, base0 + bodyH * .55f, 0), false);
            var sign = MeshKit.Obj("TaxiSign", MeshKit.Box(new Vector3(.6f, .18f, .25f)), Mats.Emissive(new Color(1, .8f, .2f), new Color(1, .7f, .1f), null, null, "taxiSign"), vis, new Vector3(0, base0 + bodyH + cabH * .92f + .12f, cabZ - cabL * .05f), false);
        }
        // collider (body) – box slightly above ground so wheels handle contact
        var bc = gameObject.AddComponent<BoxCollider>();
        bc.center = new Vector3(0, base0 + (H - base0) / 2 + .05f, 0); bc.size = new Vector3(W, H - base0 - .1f, L);

        // wheels
        float r = s.height > 1.6f ? .4f : .34f;
        var tire = Mats.Lit(new Color(.06f, .06f, .06f), .25f);
        Mesh tireMesh = MeshKit.Cylinder(r, .24f, 18), rimMesh = MeshKit.Cylinder(r * .6f, .25f, 12);
        for (int i = 0; i < 4; i++)
        {
            bool front = i < 2; float side = (i % 2 == 0) ? -1 : 1;
            var wgo = new GameObject("Wheel" + i); wgo.transform.SetParent(transform, false);
            wgo.transform.localPosition = new Vector3(side * (W / 2 - .2f), r + .18f, (front ? 1 : -1) * L * .32f);
            var w = wgo.AddComponent<WheelCollider>();
            w.mass = 20; w.radius = r; w.suspensionDistance = .22f; w.wheelDampingRate = .5f; w.forceAppPointDistance = .1f;
            var spring = w.suspensionSpring; spring.spring = s.mass * 22; spring.damper = s.mass * 2.6f; spring.targetPosition = .45f; w.suspensionSpring = spring;
            var ff = w.forwardFriction; ff.stiffness = 1.6f; w.forwardFriction = ff;
            var sf = w.sidewaysFriction; sf.stiffness = 2.0f; w.sidewaysFriction = sf;
            wc[i] = w;
            var visW = new GameObject("WheelVis").transform; visW.SetParent(vis, false);
            var t = MeshKit.Obj("Tire", tireMesh, tire, visW, Vector3.zero); t.transform.localRotation = Quaternion.Euler(0, 0, 90);
            var rim = MeshKit.Obj("Rim", rimMesh, chrome, visW, Vector3.zero, false); rim.transform.localRotation = Quaternion.Euler(0, 0, 90);
            wv[i] = visW;
        }
        // driver seat (left-hand drive)
        seat = new GameObject("Seat").transform; seat.SetParent(transform, false);
        seat.localPosition = new Vector3(-W * .22f, base0 + .02f, cabZ + cabL * .05f);

        engine = gameObject.AddComponent<AudioSource>();
        engine.clip = Sfx.Engine(); engine.loop = true; engine.spatialBlend = 1; engine.minDistance = 3; engine.maxDistance = 60; engine.volume = .0f;
        engine.Play();
    }

    public void SetColor(Color c) { color = c; bodyMat.SetColor("_BaseColor", c); }

    void FixedUpdate()
    {
        if (!rb) return;
        float spd = ForwardSpeed;
        float kmh = Mathf.Abs(spd) * 3.6f;
        // speed-sensitive steering
        float maxSteer = Mathf.Lerp(36, 9, Mathf.Clamp01(Mathf.Abs(spd) / 35));
        float wantSteer = steer * maxSteer;
        float drive = 0, brk = 0;
        if (health <= 0) { throttle = 0; }
        if (throttle > 0.05f) { if (spd < -1) brk = throttle; else drive = throttle; }
        else if (throttle < -0.05f) { if (spd > 1) brk = -throttle; else drive = throttle * .6f; }
        brk = Mathf.Max(brk, brake);
        float torqueCurve = Mathf.Lerp(1f, .35f, Mathf.Clamp01(Mathf.Abs(spd) / spec.maxSpeed));
        if (Mathf.Abs(spd) > spec.maxSpeed) drive = 0;
        for (int i = 0; i < 4; i++)
        {
            var w = wc[i];
            if (i < 2) w.steerAngle = Mathf.MoveTowards(w.steerAngle, wantSteer, Time.fixedDeltaTime * 120);
            w.motorTorque = spec.name == "دفع رباعي" || i >= 2 ? drive * spec.torque * torqueCurve * (spec.name == "دفع رباعي" ? .5f : 1) : 0;
            w.brakeTorque = brk * 4200 + (handbrake && i >= 2 ? 6000 : 0) + (Mathf.Abs(throttle) < .05f && !ai ? 60 : 0);
            var sf = w.sidewaysFriction; sf.stiffness = handbrake && i >= 2 ? .9f : 2f * Mathf.Lerp(1, .8f, Sky.I ? Sky.I.wet : 0); w.sidewaysFriction = sf;
        }
        // anti-roll bars
        AntiRoll(wc[0], wc[1], 6000); AntiRoll(wc[2], wc[3], 6000);
        // downforce
        rb.AddForce(-transform.up * Mathf.Abs(spd) * 18);
    }

    void AntiRoll(WheelCollider a, WheelCollider b, float k)
    {
        float ta = 1, tb = 1;
        bool ga = a.GetGroundHit(out var ha), gb = b.GetGroundHit(out var hb);
        if (ga) ta = (-a.transform.InverseTransformPoint(ha.point).y - a.radius) / a.suspensionDistance;
        if (gb) tb = (-b.transform.InverseTransformPoint(hb.point).y - b.radius) / b.suspensionDistance;
        float f = (ta - tb) * k;
        if (ga) rb.AddForceAtPosition(a.transform.up * -f, a.transform.position);
        if (gb) rb.AddForceAtPosition(b.transform.up * f, b.transform.position);
    }

    void Update()
    {
        for (int i = 0; i < 4; i++)
        {
            wc[i].GetWorldPose(out var p, out var q);
            wv[i].SetPositionAndRotation(p, q);
        }
        float night = Sky.I ? Sky.I.NightFactor : 0;
        bool lightsOn = night > .4f || (Sky.I && (Sky.I.weather == Weather.Fog || Sky.I.weather == Weather.Storm));
        headMat.SetColor("_EmissionColor", lightsOn ? new Color(3, 3, 2.6f) : Color.black);
        tailMat.SetColor("_EmissionColor", (brake > .1f || throttle < -.1f && ForwardSpeed > 1) ? new Color(5, 0, 0) : lightsOn ? new Color(1.5f, 0, 0) : new Color(.3f, 0, 0));
        foreach (var h in heads) { h.enabled = lightsOn && playerControlled; h.intensity = 3.5f; }
        float rpm = Mathf.Abs(ForwardSpeed) / spec.maxSpeed;
        engine.pitch = .6f + rpm * 1.8f + Mathf.Abs(throttle) * .2f;
        engine.volume = (driver || playerControlled) && health > 0 ? (playerControlled ? .35f : .15f) : 0;
        if (playerControlled && Inp.Horn) Sfx.Play(Sfx.Horn(), transform.position, .7f);
        if (health < 35 && !smokePs) MakeSmoke();
    }

    void MakeSmoke()
    {
        var g = new GameObject("Smoke"); g.transform.SetParent(transform, false); g.transform.localPosition = new Vector3(0, spec.height * .6f, spec.length * .4f);
        smokePs = g.AddComponent<ParticleSystem>();
        var m = smokePs.main; m.startLifetime = 2; m.startSpeed = 1.5f; m.startSize = 1.2f; m.startColor = new Color(.25f, .25f, .25f, .5f); m.simulationSpace = ParticleSystemSimulationSpace.World;
        var e = smokePs.emission; e.rateOverTime = 12;
        var sh = smokePs.shape; sh.shapeType = ParticleSystemShapeType.Sphere; sh.radius = .3f;
        g.GetComponent<ParticleSystemRenderer>().sharedMaterial = Mats.Particle(Mats.Dot(32));
    }

    void OnCollisionEnter(Collision c)
    {
        float imp = c.relativeVelocity.magnitude;
        if (imp > 4)
        {
            health -= imp * 1.4f;
            Sfx.Play(Sfx.Crash(), c.GetContact(0).point, Mathf.Clamp01(imp / 20f));
            if (playerControlled && CamRig.I) CamRig.I.Shake(Mathf.Clamp01(imp / 15f));
            var ped = c.collider.GetComponentInParent<Pedestrian>();
            if (ped) ped.KnockDown(c.relativeVelocity);
        }
    }

    public void Repair() { health = 100; if (smokePs) Destroy(smokePs.gameObject); smokePs = null; }
}
