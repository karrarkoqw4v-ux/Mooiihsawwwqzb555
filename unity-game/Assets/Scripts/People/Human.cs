using System.Collections.Generic;
using UnityEngine;

public enum Expression { Neutral, Happy, Angry, Sad, Surprised }
public enum Pose { Stand, Sit, Drive }

[System.Serializable]
public class HumanLook
{
    public bool female;
    public float height = 1f;      // 0.85 .. 1.15
    public float weight = 0.5f;    // 0 .. 1
    public float muscle = 0.4f;    // 0 .. 1
    public float faceWidth = 0.5f, noseSize = 0.5f, jaw = 0.5f, eyeSize = 0.5f;
    public Color skin = new Color(.78f, .58f, .43f);
    public Color hairColor = new Color(.08f, .06f, .05f);
    public Color eyeColor = new Color(.3f, .2f, .1f);
    public int hair = 1;           // index into HairNames
    public int beard = 1;          // 0 none, 1 moustache, 2 full beard
    public int outfit = 0;         // 0 shirt+trousers, 1 t-shirt+jeans, 2 dishdasha, 3 suit, 4 abaya
    public Color shirt = new Color(.2f, .35f, .6f);
    public Color pants = new Color(.18f, .18f, .22f);
    public Color shoes = new Color(.12f, .09f, .07f);

    public static readonly string[] HairNames = { "أصلع", "قصير", "مموج", "طويل", "كيرلي", "شماغ وعقال", "حجاب" };
    public static readonly string[] BeardNames = { "بدون", "شارب", "لحية" };
    public static readonly string[] OutfitNames = { "قميص وبنطلون", "تيشيرت وجينز", "دشداشة", "بدلة رسمية", "عباية" };
    public static readonly Color[] Skins = { new Color(.96f, .8f, .68f), new Color(.88f, .68f, .52f), new Color(.78f, .58f, .43f), new Color(.64f, .45f, .32f), new Color(.45f, .31f, .22f), new Color(.3f, .2f, .14f) };
    public static readonly Color[] Hairs = { new Color(.05f, .04f, .04f), new Color(.22f, .14f, .08f), new Color(.45f, .3f, .15f), new Color(.75f, .6f, .35f), new Color(.6f, .6f, .6f), new Color(.5f, .15f, .08f) };
    public static readonly Color[] Cloth = { new Color(.92f, .92f, .9f), new Color(.1f, .1f, .12f), new Color(.2f, .35f, .6f), new Color(.6f, .15f, .15f), new Color(.2f, .45f, .25f), new Color(.85f, .75f, .5f), new Color(.45f, .3f, .2f), new Color(.5f, .5f, .55f), new Color(.15f, .2f, .35f), new Color(.85f, .5f, .2f) };

    public HumanLook Clone() => (HumanLook)MemberwiseClone();

    public void Randomize(System.Random r)
    {
        female = r.NextDouble() < .45;
        height = .9f + (float)r.NextDouble() * .2f - (female ? .05f : 0);
        weight = (float)r.NextDouble(); muscle = (float)r.NextDouble() * .7f;
        faceWidth = (float)r.NextDouble(); noseSize = (float)r.NextDouble(); jaw = (float)r.NextDouble(); eyeSize = (float)r.NextDouble();
        skin = Color.Lerp(Skins[r.Next(Skins.Length)], Skins[r.Next(Skins.Length)], (float)r.NextDouble());
        hairColor = Hairs[r.NextDouble() < .7 ? r.Next(2) : r.Next(Hairs.Length)];
        eyeColor = r.NextDouble() < .8 ? new Color(.25f, .16f, .08f) : new Color(.3f, .45f, .3f);
        if (female) { hair = r.NextDouble() < .5 ? 6 : r.NextDouble() < .6 ? 3 : 4; beard = 0; outfit = r.NextDouble() < .4 ? 4 : r.Next(2); }
        else { hair = r.NextDouble() < .12 ? 5 : r.Next(0, 5); beard = r.Next(3); outfit = r.NextDouble() < .25 ? 2 : r.NextDouble() < .15 ? 3 : r.Next(2); }
        shirt = Cloth[r.Next(Cloth.Length)]; pants = Cloth[r.Next(Cloth.Length)];
        if (outfit == 4) shirt = new Color(.06f, .06f, .07f);
        if (outfit == 2) shirt = r.NextDouble() < .6 ? new Color(.93f, .92f, .88f) : Cloth[r.Next(Cloth.Length)];
    }
}

// Procedural, fully customisable humanoid with skeleton hierarchy, facial features (eyes, iris, eyelids,
// brows, lips, teeth), clothing styles and procedural animation (walk/run/sit/drive, facial expressions,
// blinking, lip movement while talking, head look-at).
public class Human : MonoBehaviour
{
    public HumanLook look = new HumanLook();
    public float speed;              // m/s planar, drives locomotion
    public Pose pose = Pose.Stand;
    public Expression expression = Expression.Neutral;
    public bool talking;
    public Transform lookTarget;
    public bool grounded = true;

    Transform root, hips, spine, chest, neck, head, jaw;
    Transform[] thigh = new Transform[2], shin = new Transform[2], foot = new Transform[2];
    Transform[] upper = new Transform[2], fore = new Transform[2], hand = new Transform[2];
    Transform[] brow = new Transform[2], lid = new Transform[2], eye = new Transform[2];
    Transform mouth, teeth;
    float phase, blinkT = 2, blink, talkT;
    float hipH, legLen;
    Vector3 browBase0, browBase1;
    readonly List<Mesh> ownedMeshes = new List<Mesh>();
    GameObject imported; Animator anim;

    public void Build(HumanLook l)
    {
        look = l.Clone();
        if (root) Destroy(root.gameObject);
        foreach (var m in ownedMeshes) Destroy(m);
        ownedMeshes.Clear();
        imported = null; anim = null;

        // Imported humanoid (e.g. Mixamo/Blender FBX placed in Assets/Import/Characters) takes priority
        var prefab = Resources.Load<GameObject>(look.female ? "Characters/Female" : "Characters/Male");
        if (prefab)
        {
            imported = Instantiate(prefab, transform);
            imported.transform.localPosition = Vector3.zero; imported.transform.localRotation = Quaternion.identity;
            imported.transform.localScale = Vector3.one * look.height;
            anim = imported.GetComponentInChildren<Animator>();
            root = imported.transform;
            return;
        }

        root = new GameObject("Body").transform; root.SetParent(transform, false);
        float H = look.height, Wt = Mathf.Lerp(.85f, 1.3f, look.weight), Mu = Mathf.Lerp(.9f, 1.15f, look.muscle);
        bool fem = look.female;
        legLen = .88f * H; hipH = legLen + .04f;

        var skinM = Mats.Lit(look.skin, .38f);
        var shirtM = Mats.Lit(look.shirt, look.outfit == 3 ? .3f : .12f);
        var pantsM = Mats.Lit(look.pants, .1f);
        var shoeM = Mats.Lit(look.shoes, .55f);
        var hairM = Mats.Lit(look.hairColor, .35f);
        bool robe = look.outfit == 2 || look.outfit == 4;
        bool shortSleeve = look.outfit == 1;
        if (look.outfit == 1) pantsM = Mats.Lit(new Color(.22f, .3f, .48f), .15f);

        hips = Bone("Hips", root, new Vector3(0, hipH, 0));
        Part(MeshKit.Ellipsoid(.16f * Wt * (fem ? 1.12f : 1), .12f, .11f * Wt), robe ? shirtM : pantsM, hips, new Vector3(0, .02f, 0));

        spine = Bone("Spine", hips, new Vector3(0, .08f, 0));
        chest = Bone("Chest", spine, new Vector3(0, .0f, 0));
        float sw = (fem ? .9f : 1f) * Mu;
        var torsoProf = fem
            ? new[] { new Vector2(0, .13f * Wt), new Vector2(.12f, .12f * Wt), new Vector2(.25f, .14f * Wt), new Vector2(.34f, .16f), new Vector2(.44f, .15f), new Vector2(.5f, .1f), new Vector2(.53f, .05f) }
            : new[] { new Vector2(0, .14f * Wt), new Vector2(.12f, .145f * Wt), new Vector2(.26f, .16f * Mu), new Vector2(.38f, .175f * Mu), new Vector2(.47f, .16f * Mu), new Vector2(.53f, .1f), new Vector2(.56f, .05f) };
        Part(MeshKit.Lathe(torsoProf, 18, 1.22f * sw, .72f * Mathf.Lerp(1, Wt, .6f)), shirtM, chest, Vector3.zero);
        if (fem) Part(MeshKit.Ellipsoid(.16f, .07f, .08f), shirtM, chest, new Vector3(0, .34f, .07f));
        if (look.outfit == 3)
        {
            // suit: tie + white collar
            Part(MeshKit.Box(new Vector3(.05f, .32f, .02f)), Mats.Lit(new Color(.55f, .08f, .1f), .4f), chest, new Vector3(0, .3f, .13f));
            Part(MeshKit.Ellipsoid(.07f, .03f, .07f), Mats.Lit(Color.white, .2f), chest, new Vector3(0, .53f, .02f));
        }
        if (robe)
        {
            float len = hipH - .06f;
            var robeProf = new[] { new Vector2(-len, .26f * Wt), new Vector2(-len * .6f, .22f * Wt), new Vector2(-len * .25f, .18f * Wt), new Vector2(0, .155f * Wt), new Vector2(.05f, .14f * Wt) };
            Part(MeshKit.Lathe(robeProf, 18, 1.15f, .85f, false, false), shirtM, hips, new Vector3(0, .02f, 0));
        }

        neck = Bone("Neck", chest, new Vector3(0, .53f, 0));
        Part(MeshKit.Limb(.1f, .05f, .055f, 10), skinM, neck, new Vector3(0, .09f, 0));
        head = Bone("Head", neck, new Vector3(0, .1f, 0));
        BuildHead(skinM, hairM);

        for (int s = 0; s < 2; s++)
        {
            float side = s == 0 ? -1 : 1;
            // arms
            var sh = Bone(s == 0 ? "ShoulderL" : "ShoulderR", chest, new Vector3(side * .19f * sw * Mathf.Lerp(1, Wt, .4f), .47f, 0));
            upper[s] = sh;
            Part(MeshKit.Ellipsoid(.065f * Mu, .06f, .065f), shirtM, sh, Vector3.zero);
            Part(MeshKit.Limb(.28f * H, .055f * Mu * Mathf.Lerp(1, Wt, .5f), .045f * Mu, 10), shirtM, sh, Vector3.zero);
            fore[s] = Bone("Fore", sh, new Vector3(0, -.29f * H, 0));
            Part(MeshKit.Limb(.25f * H, .045f * Mathf.Lerp(1, Wt, .4f), .033f, 10), shortSleeve ? skinM : shirtM, fore[s], Vector3.zero);
            if (!shortSleeve) Part(MeshKit.Limb(.03f, .034f, .032f, 8), skinM, fore[s], new Vector3(0, -.24f * H, 0));
            hand[s] = Bone("Hand", fore[s], new Vector3(0, -.26f * H, 0));
            Part(MeshKit.Ellipsoid(.028f, .055f, .045f), skinM, hand[s], new Vector3(0, -.05f, 0));
            Part(MeshKit.Ellipsoid(.015f, .03f, .015f), skinM, hand[s], new Vector3(0, -.03f, .04f)).transform.localRotation = Quaternion.Euler(30, 0, 0);

            // legs
            thigh[s] = Bone("Thigh", hips, new Vector3(side * .09f * Wt, -.03f, 0));
            if (!robe || true) Part(MeshKit.Limb(.43f * H, .085f * Mathf.Lerp(1, Wt, .7f) * (fem ? 1.08f : 1), .06f, 12), pantsM, thigh[s], Vector3.zero);
            shin[s] = Bone("Shin", thigh[s], new Vector3(0, -.44f * H, 0));
            Part(MeshKit.Limb(.41f * H, .058f * Mathf.Lerp(1, Wt, .4f), .042f, 12), robe ? skinM : pantsM, shin[s], Vector3.zero);
            foot[s] = Bone("Foot", shin[s], new Vector3(0, -.42f * H, 0));
            Part(MeshKit.Ellipsoid(.05f, .045f, .13f), shoeM, foot[s], new Vector3(0, -.02f, .05f));
        }
        root.localPosition = Vector3.zero;
        SetLayer(root, gameObject.layer);
    }

    void BuildHead(Material skinM, Material hairM)
    {
        float fw = Mathf.Lerp(.9f, 1.1f, look.faceWidth);
        // skull + face
        Part(MeshKit.Ellipsoid(.093f * fw, .118f, .105f), skinM, head, new Vector3(0, .1f, 0));
        jaw = Bone("Jaw", head, new Vector3(0, .055f, .015f));
        Part(MeshKit.Ellipsoid(.075f * fw * Mathf.Lerp(.9f, 1.1f, look.jaw), .055f, .08f), skinM, jaw, new Vector3(0, -.01f, .02f));
        // cheeks
        for (int s = -1; s <= 1; s += 2) Part(MeshKit.Ellipsoid(.035f, .03f, .03f), skinM, head, new Vector3(s * .05f * fw, .085f, .07f));
        // nose
        float ns = Mathf.Lerp(.8f, 1.3f, look.noseSize);
        var nose = Part(MeshKit.Ellipsoid(.017f * ns, .035f * ns, .022f * ns), skinM, head, new Vector3(0, .1f, .105f));
        nose.transform.localRotation = Quaternion.Euler(-15, 0, 0);
        // ears
        for (int s = -1; s <= 1; s += 2) Part(MeshKit.Ellipsoid(.012f, .032f, .022f), skinM, head, new Vector3(s * .094f * fw, .105f, 0));
        // eyes: sclera, iris, pupil, eyelid
        var white = Mats.Lit(new Color(.95f, .94f, .92f), .85f);
        var iris = Mats.Lit(look.eyeColor, .9f);
        var pupil = Mats.Lit(Color.black, .95f);
        float es = Mathf.Lerp(.85f, 1.15f, look.eyeSize);
        for (int s = 0; s < 2; s++)
        {
            float side = s == 0 ? -1 : 1;
            eye[s] = Bone("Eye", head, new Vector3(side * .034f * fw, .127f, .083f));
            Part(MeshKit.Ellipsoid(.016f * es, .012f * es, .01f), white, eye[s], Vector3.zero, false);
            Part(MeshKit.Ellipsoid(.0085f * es, .0085f * es, .004f), iris, eye[s], new Vector3(0, 0, .008f), false);
            Part(MeshKit.Ellipsoid(.004f * es, .004f * es, .002f), pupil, eye[s], new Vector3(0, 0, .0115f), false);
            lid[s] = Bone("Lid", head, new Vector3(side * .034f * fw, .136f, .084f));
            Part(MeshKit.Ellipsoid(.018f * es, .008f, .012f), skinM, lid[s], Vector3.zero, false);
            brow[s] = Bone("Brow", head, new Vector3(side * .036f * fw, .152f, .093f));
            Part(MeshKit.Ellipsoid(.022f, .005f, .006f), hairM, brow[s], Vector3.zero, false);
        }
        browBase0 = brow[0].localPosition; browBase1 = brow[1].localPosition;
        // mouth: lips + teeth
        teeth = Bone("Teeth", jaw, new Vector3(0, .012f, .085f));
        Part(MeshKit.Box(new Vector3(.034f, .012f, .008f)), Mats.Lit(new Color(.96f, .95f, .9f), .7f), teeth, Vector3.zero, false);
        mouth = Bone("Mouth", head, new Vector3(0, .062f, .097f));
        var lips = Mats.Lit(Color.Lerp(look.skin, new Color(.6f, .25f, .25f), .45f), .55f);
        Part(MeshKit.Ellipsoid(.024f, .006f, .008f), lips, mouth, new Vector3(0, .006f, 0), false);
        Part(MeshKit.Ellipsoid(.023f, .007f, .009f), lips, mouth, new Vector3(0, -.007f, 0), false);

        // facial hair
        if (look.beard >= 1 && !look.female) Part(MeshKit.Ellipsoid(.028f, .007f, .01f), hairM, head, new Vector3(0, .074f, .1f), false);
        if (look.beard == 2 && !look.female) Part(MeshKit.Ellipsoid(.08f * fw, .06f, .07f), hairM, jaw, new Vector3(0, -.018f, .03f));

        // hair styles
        switch (look.hair)
        {
            case 1: Part(MeshKit.Ellipsoid(.098f * fw, .085f, .108f), hairM, head, new Vector3(0, .14f, -.008f)); break;
            case 2:
                Part(MeshKit.Ellipsoid(.1f * fw, .09f, .112f), hairM, head, new Vector3(0, .145f, -.01f));
                Part(MeshKit.Ellipsoid(.07f, .03f, .05f), hairM, head, new Vector3(.02f, .215f, .05f)); break;
            case 3:
                Part(MeshKit.Ellipsoid(.1f * fw, .09f, .112f), hairM, head, new Vector3(0, .145f, -.01f));
                Part(MeshKit.Lathe(new[] { new Vector2(-.22f, .07f), new Vector2(-.1f, .095f), new Vector2(0, .1f), new Vector2(.04f, .09f) }, 14, fw, .9f), hairM, head, new Vector3(0, .12f, -.025f)); break;
            case 4:
                for (int k = 0; k < 14; k++)
                {
                    float a = k / 14f * Mathf.PI * 2;
                    Part(MeshKit.Ellipsoid(.045f, .045f, .045f), hairM, head, new Vector3(Mathf.Cos(a) * .075f, .16f + Mathf.Sin(k * 1.7f) * .03f, Mathf.Sin(a) * .07f - .015f), false);
                }
                Part(MeshKit.Ellipsoid(.1f, .09f, .11f), hairM, head, new Vector3(0, .15f, -.01f)); break;
            case 5:
                // shmagh (red & white keffiyeh) with black agal
                var tex = Mats.Stripes(32, 32, new Color(.92f, .9f, .88f, 1), new Color(.7f, .1f, .12f, 1), 8, true);
                var shm = Mats.Lit(Color.white, .1f, 0, tex, "shmagh");
                Part(MeshKit.Ellipsoid(.108f * fw, .1f, .118f), shm, head, new Vector3(0, .14f, -.01f));
                Part(MeshKit.Lathe(new[] { new Vector2(-.28f, .16f), new Vector2(-.12f, .13f), new Vector2(0, .11f) }, 14, 1, 1, false, false), shm, head, new Vector3(0, .12f, -.05f));
                Part(MeshKit.Lathe(new[] { new Vector2(0, .105f), new Vector2(.012f, .108f), new Vector2(.024f, .105f) }, 16, fw, 1.08f, false, false), Mats.Lit(new Color(.03f, .03f, .03f), .3f), head, new Vector3(0, .185f, -.01f));
                break;
            case 6:
                // hijab: covers hair & neck, face open
                var hj = Mats.Lit(look.shirt == look.hairColor ? new Color(.2f, .2f, .3f) : Color.Lerp(look.shirt, Color.white, .25f), .15f);
                Part(MeshKit.Ellipsoid(.108f * fw, .128f, .118f), hj, head, new Vector3(0, .11f, -.012f));
                Part(MeshKit.Lathe(new[] { new Vector2(-.16f, .2f), new Vector2(-.08f, .12f), new Vector2(0, .1f) }, 16, 1, 1, false, false), hj, head, new Vector3(0, .02f, -.01f));
                break;
        }
    }

    Transform Bone(string n, Transform parent, Vector3 lp)
    {
        var t = new GameObject(n).transform; t.SetParent(parent, false); t.localPosition = lp; return t;
    }

    GameObject Part(Mesh m, Material mat, Transform parent, Vector3 lp, bool shadow = true)
    {
        ownedMeshes.Add(m);
        return MeshKit.Obj("p", m, mat, parent, lp, shadow);
    }

    static void SetLayer(Transform t, int layer) { t.gameObject.layer = layer; foreach (Transform c in t) SetLayer(c, layer); }

    // ---------------- animation ----------------
    void LateUpdate()
    {
        if (!root) return;
        float dt = Time.deltaTime;
        if (imported)
        {
            if (!anim) return;
            anim.SetFloat("Speed", speed);
            anim.SetBool("Sit", pose == Pose.Sit);
            anim.SetBool("Drive", pose == Pose.Drive);
            return;
        }
        float run = Mathf.InverseLerp(2.2f, 5.5f, speed);
        float walk = Mathf.Clamp01(speed / 1.2f);
        float freq = Mathf.Lerp(1.7f, 2.6f, run);
        phase += dt * freq * Mathf.PI * 2 * Mathf.Clamp(speed / Mathf.Lerp(1.5f, 5f, run), .6f, 1.6f) * (walk > .02f ? 1 : 0);
        float sp = Mathf.Sin(phase), cp = Mathf.Cos(phase);
        float legAmp = Mathf.Lerp(28, 50, run) * walk, armAmp = Mathf.Lerp(22, 55, run) * walk;
        float breathe = Mathf.Sin(Time.time * 1.6f) * .006f;

        if (pose == Pose.Stand)
        {
            hips.localPosition = new Vector3(Mathf.Sin(phase) * .02f * walk, hipH - Mathf.Abs(cp) * .035f * walk * (1 + run) + (grounded ? 0 : .05f), 0);
            hips.localRotation = Quaternion.Euler(0, sp * 6 * walk, sp * 3 * walk);
            spine.localRotation = Quaternion.Euler(Mathf.Lerp(2, 14, run) * walk, -sp * 9 * walk, 0);
            chest.localRotation = Quaternion.Euler(breathe * 60, 0, 0);
            for (int s = 0; s < 2; s++)
            {
                float sg = s == 0 ? 1 : -1;
                float legSwing = sg * sp * legAmp;
                thigh[s].localRotation = Quaternion.Euler(-legSwing + (grounded ? 0 : -25), 0, 0);
                float knee = Mathf.Max(0, sg * Mathf.Sin(phase + 1.4f)) * Mathf.Lerp(45, 95, run) * walk + (grounded ? 3 : 45);
                shin[s].localRotation = Quaternion.Euler(knee, 0, 0);
                foot[s].localRotation = Quaternion.Euler(-knee * .3f + legSwing * .2f, 0, 0);
                upper[s].localRotation = Quaternion.Euler(legSwing * armAmp / Mathf.Max(legAmp, 1) * (walk > 0 ? 1 : 0), 0, sg * -(5 + run * 5));
                fore[s].localRotation = Quaternion.Euler(-(10 + run * 70 + Mathf.Max(0, -sg * sp) * 20 * walk), 0, 0);
                hand[s].localRotation = Quaternion.identity;
            }
        }
        else
        {
            bool drive = pose == Pose.Drive;
            hips.localPosition = new Vector3(0, hipH - legLen * .52f, 0);
            hips.localRotation = Quaternion.identity;
            spine.localRotation = Quaternion.Euler(drive ? -8 : -4, 0, 0);
            for (int s = 0; s < 2; s++)
            {
                float sg = s == 0 ? 1 : -1;
                thigh[s].localRotation = Quaternion.Euler(-85, sg * -6, 0);
                shin[s].localRotation = Quaternion.Euler(drive ? 70 : 88, 0, 0);
                foot[s].localRotation = Quaternion.Euler(drive ? 10 : 0, 0, 0);
                upper[s].localRotation = Quaternion.Euler(drive ? -55 : -15, 0, sg * -10);
                fore[s].localRotation = Quaternion.Euler(drive ? -35 : -60, sg * 20, 0);
            }
        }

        // head look-at (procedural IK, clamped)
        Quaternion headRot = Quaternion.identity;
        if (lookTarget)
        {
            Vector3 dir = neck.InverseTransformDirection((lookTarget.position + Vector3.up * 1.55f - head.position).normalized);
            float yaw = Mathf.Clamp(Mathf.Atan2(dir.x, dir.z) * Mathf.Rad2Deg, -65, 65);
            float pit = Mathf.Clamp(-Mathf.Asin(Mathf.Clamp(dir.y, -1, 1)) * Mathf.Rad2Deg, -30, 30);
            if (dir.z > -0.2f) headRot = Quaternion.Euler(pit, yaw, 0);
        }
        head.localRotation = Quaternion.Slerp(head.localRotation, headRot, dt * 5);

        // face
        blinkT -= dt;
        if (blinkT < 0) { blink = 1; blinkT = Random.Range(2f, 5f); }
        blink = Mathf.MoveTowards(blink, 0, dt * 8);
        float browUp = 0, browAngle = 0, smile = 0, open = 0, lidDown = 0;
        switch (expression)
        {
            case Expression.Happy: smile = 1; browUp = .003f; break;
            case Expression.Angry: browAngle = 18; browUp = -.004f; smile = -.4f; lidDown = .3f; break;
            case Expression.Sad: browAngle = -15; smile = -.7f; lidDown = .45f; break;
            case Expression.Surprised: browUp = .008f; open = .9f; break;
        }
        if (talking) { talkT += dt * 14; open = Mathf.Max(open, (Mathf.Sin(talkT) * .5f + .5f) * (Mathf.Sin(talkT * .37f) * .3f + .7f) * .7f); }
        jaw.localRotation = Quaternion.Euler(open * 14, 0, 0);
        mouth.localScale = new Vector3(1 + smile * .18f + open * -.1f, 1 + open * 1.6f, 1);
        mouth.localPosition = new Vector3(0, .062f - open * .006f + smile * .002f, .097f);
        teeth.gameObject.SetActive(open > .15f || smile > .5f);
        brow[0].localPosition = browBase0 + Vector3.up * browUp; brow[1].localPosition = browBase1 + Vector3.up * browUp;
        brow[0].localRotation = Quaternion.Euler(0, 0, -browAngle); brow[1].localRotation = Quaternion.Euler(0, 0, browAngle);
        float lidY = Mathf.Max(blink, lidDown);
        for (int s = 0; s < 2; s++)
        {
            lid[s].localScale = new Vector3(1, 1 + lidY * 1.6f, 1);
            lid[s].localPosition = new Vector3(lid[s].localPosition.x, .136f - lidY * .006f, .084f);
        }
    }

    public Transform HandBone(int s) => hand[s];
    public Transform HeadBone => head;

    void OnDestroy() { foreach (var m in ownedMeshes) if (m) Destroy(m); }
}
