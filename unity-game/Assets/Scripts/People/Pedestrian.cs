using UnityEngine;

// A citizen with a daily routine: walks sidewalks (crossing at zebras when the light allows),
// stops to chat, sits on benches, visits shops, goes home at night, reacts to danger.
public class Pedestrian : MonoBehaviour
{
    public Human body;
    public Activity act = Activity.Walk;
    public string job;
    public int homeBlockX, homeBlockZ;
    Vector3 target;
    float actT, downT;
    Vector2Int block; int corner;
    Rigidbody rag;
    public bool isPassenger;

    public void Init(Human h, Vector3 pos)
    {
        body = h;
        Relocate(pos);
        var col = gameObject.AddComponent<CapsuleCollider>(); col.height = 1.7f; col.radius = .28f; col.center = Vector3.up * .85f;
        string[] jobs = { "طالب", "موظف", "بائع", "سائق", "مهندس", "طبيب", "معلّم", "متقاعد" };
        job = jobs[Random.Range(0, jobs.Length)];
    }

    public void Relocate(Vector3 pos)
    {
        transform.position = pos;
        block = new Vector2Int(Mathf.Clamp(Mathf.FloorToInt(pos.x / City.P), 0, City.NB - 1), Mathf.Clamp(Mathf.FloorToInt(pos.z / City.P), 0, City.NB - 1));
        corner = Random.Range(0, 4);
        target = CornerPos(block, corner);
        act = Activity.Walk; crossing = false;
        if (body) { body.pose = Pose.Stand; body.talking = false; }
    }

    // sidewalk corners around a block (2.2 m in from the curb)
    static Vector3 CornerPos(Vector2Int b, int c)
    {
        float x0 = City.Line(b.x) + City.ROAD / 2 + 2f, x1 = City.Line(b.x + 1) - City.ROAD / 2 - 2f;
        float z0 = City.Line(b.y) + City.ROAD / 2 + 2f, z1 = City.Line(b.y + 1) - City.ROAD / 2 - 2f;
        Vector3[] cs = { new Vector3(x0, City.CURB, z0), new Vector3(x1, City.CURB, z0), new Vector3(x1, City.CURB, z1), new Vector3(x0, City.CURB, z1) };
        return cs[c & 3];
    }

    void Update()
    {
        float dt = Time.deltaTime;
        if (act == Activity.Down)
        {
            downT -= dt;
            if (downT < 0 && rag) { Destroy(rag); rag = null; transform.rotation = Quaternion.Euler(0, transform.eulerAngles.y, 0); act = Activity.Walk; body.expression = Expression.Angry; }
            return;
        }
        if (isPassenger) return;
        Vector3 pp = Player.I ? Player.I.Position : transform.position;
        // danger: fast car close by
        if (Player.I && Player.I.car && act != Activity.Flee)
        {
            float d = Vector3.Distance(pp, transform.position);
            if (d < 9 && Player.I.car.Speed > 8) { act = Activity.Flee; actT = 3; body.expression = Expression.Surprised; Vector3 away = (transform.position - pp); away.y = 0; target = transform.position + away.normalized * 8; }
        }
        float speed = 0;
        actT -= dt;
        switch (act)
        {
            case Activity.Walk:
            case Activity.Flee:
                Vector3 to = target - transform.position; to.y = 0;
                float spd = act == Activity.Flee ? 5.5f : 1.35f;
                // wait at crossing if light is red for pedestrians (crossing between blocks)
                if (crossing && !CrossAllowed()) { spd = 0; }
                if (to.magnitude < .5f) { NextTarget(); }
                else
                {
                    Vector3 step = to.normalized * spd * dt;
                    transform.position += step;
                    if (step.sqrMagnitude > 0) transform.rotation = Quaternion.Slerp(transform.rotation, Quaternion.LookRotation(to), dt * 6);
                    speed = spd;
                }
                if (act == Activity.Flee && actT < 0) { act = Activity.Walk; body.expression = Expression.Neutral; NextTarget(); }
                break;
            case Activity.Idle:
            case Activity.Talk:
            case Activity.Sit:
                if (actT < 0) { act = Activity.Walk; body.talking = false; body.pose = Pose.Stand; body.lookTarget = null; NextTarget(); }
                break;
        }
        // stand on ground height (sidewalk vs road)
        Vector3 p = transform.position;
        float gy = OnRoad(p) ? 0 : City.CURB;
        p.y = Mathf.MoveTowards(p.y, gy, dt * 2); transform.position = p;
        body.speed = speed;
        // look at player when near
        if (Player.I && !Player.I.car && act != Activity.Talk && Vector3.Distance(Player.I.transform.position, transform.position) < 4) body.lookTarget = Player.I.transform;
        else if (act != Activity.Talk) body.lookTarget = null;
    }

    static bool OnRoad(Vector3 p)
    {
        float mx = Mathf.Repeat(p.x + City.ROAD / 2, City.P), mz = Mathf.Repeat(p.z + City.ROAD / 2, City.P);
        return mx < City.ROAD || mz < City.ROAD;
    }

    bool crossing; int crossAxis; Vector2Int crossNode;
    bool CrossAllowed()
    {
        // pedestrians crossing along axis X need cars on Z to be red
        return City.LightState(crossNode.x, crossNode.y, crossAxis == 0 ? 1 : 0) == 2 || Vector3.Distance(transform.position, target) < City.ROAD - 1 && OnRoad(transform.position);
    }

    void NextTarget()
    {
        crossing = false;
        float r = Random.value;
        float night = Sky.I ? Sky.I.NightFactor : 0;
        if (r < .12f && night < .5f) { act = Activity.Idle; actT = Random.Range(2f, 6f); return; }
        if (r < .18f)
        {
            // chat with someone nearby
            var other = Pedestrians.I.Nearest(this, 6);
            if (other && other.act == Activity.Walk)
            {
                act = Activity.Talk; actT = Random.Range(5f, 10f); body.talking = true; body.lookTarget = other.transform;
                other.act = Activity.Talk; other.actT = actT; other.body.talking = true; other.body.lookTarget = transform;
                body.expression = Random.value < .6f ? Expression.Happy : Expression.Neutral;
                return;
            }
        }
        if (r < .25f && City.I.benches.Count > 0)
        {
            var b = City.I.benches[Random.Range(0, City.I.benches.Count)];
            if (Vector3.Distance(b.position, transform.position) < 15)
            {
                transform.position = b.position - b.forward * .1f + Vector3.down * .5f;
                transform.rotation = Quaternion.LookRotation(-b.forward);
                act = Activity.Sit; body.pose = Pose.Sit; actT = Random.Range(6f, 14f); return;
            }
        }
        // continue around block or cross to neighbour block
        if (Random.value < .3f)
        {
            int c = corner;
            Vector2Int nb = block;
            // corners: 0 (x0,z0) 1 (x1,z0) 2 (x1,z1) 3 (x0,z1)
            bool alongX = Random.value < .5f;
            int[] crossX = { 1, 0, 3, 2 }; int[] crossZ = { 3, 2, 1, 0 };
            Vector2Int[] stepX = { Vector2Int.left, Vector2Int.right, Vector2Int.right, Vector2Int.left };
            Vector2Int[] stepZ = { Vector2Int.down, Vector2Int.down, Vector2Int.up, Vector2Int.up };
            nb = block + (alongX ? stepX[c] : stepZ[c]);
            if (nb.x >= 0 && nb.y >= 0 && nb.x < City.NB && nb.y < City.NB)
            {
                block = nb; corner = alongX ? crossX[c] : crossZ[c];
                target = CornerPos(block, corner);
                crossing = true; crossAxis = alongX ? 0 : 1;
                crossNode = City.NearestNode(Vector3.Lerp(transform.position, target, .5f));
                body.expression = Expression.Neutral;
                return;
            }
        }
        corner = (corner + (Random.value < .5f ? 1 : 3)) & 3;
        target = CornerPos(block, corner);
    }

    public void KnockDown(Vector3 v)
    {
        if (act == Activity.Down) return;
        act = Activity.Down; downT = 6;
        rag = gameObject.AddComponent<Rigidbody>(); rag.mass = 70;
        rag.AddForce(v * 40 + Vector3.up * 200, ForceMode.Impulse);
        body.expression = Expression.Sad;
        Game.I.Wanted(1);
    }
}
