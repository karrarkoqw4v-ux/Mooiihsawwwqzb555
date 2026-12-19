using UnityEngine;

// Player on foot (CharacterController) + entering/exiting/driving cars.
public class Player : MonoBehaviour
{
    public static Player I;
    public Human body;
    public CharacterController cc;
    public Car car;            // car currently driven
    public Car ownedCar;       // last car the player owns
    Vector3 vel;
    float stepT;
    public float hunger = 100, health = 100;

    void Awake()
    {
        I = this;
        cc = gameObject.AddComponent<CharacterController>();
        cc.height = 1.75f; cc.radius = .3f; cc.center = new Vector3(0, .9f, 0); cc.stepOffset = .4f; cc.slopeLimit = 50;
        body = gameObject.AddComponent<Human>();
    }

    public void SetLook(HumanLook l) { body.Build(l); }

    void Update()
    {
        if (car) { Drive(); return; }
        Walk();
        if (Inp.Vehicle) TryEnterCar();
        hunger = Mathf.Max(0, hunger - Time.deltaTime * .12f);
        if (hunger <= 0) health = Mathf.Max(0, health - Time.deltaTime * .5f);
        if (health <= 0) Game.I.Respawn();
    }

    void Walk()
    {
        Transform cam = Camera.main.transform;
        Vector3 f = cam.forward; f.y = 0; f.Normalize();
        Vector3 r = cam.right; r.y = 0; r.Normalize();
        Vector3 move = f * Inp.Move.y + r * Inp.Move.x;
        float mag = Mathf.Clamp01(move.magnitude);
        float spd = Inp.Sprint ? 6.2f : 2.4f;
        Vector3 hv = move.normalized * mag * spd;
        if (mag > .05f) transform.rotation = Quaternion.Slerp(transform.rotation, Quaternion.LookRotation(move), Time.deltaTime * 10);
        if (cc.isGrounded)
        {
            vel.y = -2f;
            if (Inp.Jump && !Inp.UiOpen) vel.y = 5.2f;
        }
        vel.y += Physics.gravity.y * Time.deltaTime;
        Vector3 horiz = new Vector3(vel.x, 0, vel.z);
        horiz = Vector3.Lerp(horiz, hv, Time.deltaTime * (cc.isGrounded ? 12 : 2));
        vel.x = horiz.x; vel.z = horiz.z;
        cc.Move(vel * Time.deltaTime);
        body.speed = new Vector3(cc.velocity.x, 0, cc.velocity.z).magnitude;
        body.grounded = cc.isGrounded;
        body.pose = Pose.Stand;
        if (body.speed > .5f && cc.isGrounded)
        {
            stepT -= Time.deltaTime * body.speed / 1.4f;
            if (stepT < 0) { stepT = 1; Sfx.Play(Sfx.Step(), transform.position, .25f, .5f); }
        }
        if (transform.position.y < -20) Game.I.Respawn();
    }

    public Car NearestCar(float maxD)
    {
        Car best = null; float bd = maxD;
        foreach (var c in Traffic.I.Cars)
        {
            if (!c) continue;
            float d = Vector3.Distance(c.transform.position, transform.position);
            if (d < bd) { bd = d; best = c; }
        }
        return best;
    }

    void TryEnterCar()
    {
        var c = NearestCar(4.5f);
        if (!c) return;
        if (!c.owned && c.driver)
        {
            // carjacking an AI car: the driver gets out angry and walks away
            var d = c.driver; c.driver = null;
            d.transform.SetParent(null);
            Pedestrians.I.Adopt(d, c.transform.position - c.transform.right * 2.2f);
            d.expression = Expression.Angry;
            Game.I.Wanted(1);
        }
        var td = c.GetComponent<TrafficDriver>(); if (td) Destroy(td);
        car = c; c.playerControlled = true; c.ai = false;
        cc.enabled = false;
        transform.SetParent(c.seat, false);
        transform.localPosition = Vector3.zero; transform.localRotation = Quaternion.identity;
        body.pose = Pose.Drive; body.speed = 0;
        CamRig.I.target = c.transform; CamRig.I.driving = true;
        UI.I.Toast(Arabic.Fix("ركبت: " + c.spec.name));
    }

    void Drive()
    {
        car.throttle = Inp.Move.y;
        car.steer = Inp.Move.x;
        car.handbrake = Inp.Brake;
        car.brake = 0;
        if (Inp.Vehicle && car.Speed < 6) ExitCar();
    }

    public void ExitCar()
    {
        var c = car; car = null;
        c.playerControlled = false; c.throttle = 0; c.steer = 0; c.brake = 1; c.handbrake = true;
        transform.SetParent(null);
        Vector3 p = c.transform.position - c.transform.right * (c.spec.width / 2 + .8f);
        if (Physics.CheckCapsule(p + Vector3.up * .5f, p + Vector3.up * 1.5f, .3f, ~0, QueryTriggerInteraction.Ignore)) p = c.transform.position + c.transform.right * (c.spec.width / 2 + .8f);
        transform.SetPositionAndRotation(p + Vector3.up * .1f, Quaternion.LookRotation(c.transform.forward));
        cc.enabled = true;
        body.pose = Pose.Stand;
        CamRig.I.target = transform; CamRig.I.driving = false;
    }

    public Vector3 Position => car ? car.transform.position : transform.position;
}
