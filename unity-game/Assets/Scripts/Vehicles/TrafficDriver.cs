using System.Collections.Generic;
using UnityEngine;

// AI drivers following the road graph on the right-hand lane, obeying traffic lights,
// keeping distance from obstacles (raycast) and turning at intersections.
public class TrafficDriver : MonoBehaviour
{
    public Car car;
    Vector2Int from, to;
    float cruise;
    float stuck;

    public void Init(Car c, Vector2Int a, Vector2Int b)
    {
        car = c; from = a; to = b; car.ai = true; cruise = Random.Range(9f, 13f);
    }

    Vector3 Dir => (City.Node(to.x, to.y) - City.Node(from.x, from.y)).normalized;
    Vector3 LaneOffset => Vector3.Cross(Vector3.up, Dir) * 3.4f; // right-hand traffic

    void FixedUpdate()
    {
        if (!car || car.playerControlled) { enabled = false; return; }
        Vector3 pos = transform.position;
        Vector3 target = City.Node(to.x, to.y) + LaneOffset;
        Vector3 toT = target - pos; toT.y = 0;
        float distEnd = toT.magnitude;

        // choose next node when close to intersection
        if (distEnd < 6f)
        {
            var opts = new List<Vector2Int>();
            Vector2Int d = to - from;
            Vector2Int[] dirs = { d, new Vector2Int(-d.y, d.x), new Vector2Int(d.y, -d.x) };
            foreach (var dd in dirs) { var n = to + dd; if (City.ValidNode(n)) opts.Add(n); }
            if (opts.Count == 0) opts.Add(from);
            var next = Random.value < .6f && opts.Contains(to + d) ? to + d : opts[Random.Range(0, opts.Count)];
            from = to; to = next;
            target = City.Node(to.x, to.y) + LaneOffset; toT = target - pos; toT.y = 0; distEnd = toT.magnitude;
        }
        // steering towards a look-ahead point on the lane
        Vector3 lanePoint = City.Node(from.x, from.y) + LaneOffset;
        Vector3 along = Vector3.Project(pos - lanePoint, Dir);
        Vector3 aim = lanePoint + along + Dir * 9f;
        Vector3 local = transform.InverseTransformPoint(aim);
        car.steer = Mathf.Clamp(Mathf.Atan2(local.x, local.z) * 2f, -1, 1);

        float want = cruise * (1 - Mathf.Abs(car.steer) * .5f);
        // traffic light at the upcoming intersection
        float stopDist = distEnd - City.ROAD / 2 - 3.5f;
        int axis = Mathf.Abs(Dir.x) > .5f ? 0 : 1;
        int st = City.LightState(to.x, to.y, axis);
        if (st != 0 && stopDist > 0 && stopDist < 22) want = Mathf.Min(want, Mathf.Max(0, (stopDist - 1) * .7f));
        // obstacle ahead
        Vector3 origin = pos + Vector3.up * .8f + transform.forward * (car.spec.length / 2 + .3f);
        if (Physics.SphereCast(origin, .9f, transform.forward, out var hit, 16f, ~0, QueryTriggerInteraction.Ignore))
        {
            if (!hit.collider.transform.IsChildOf(transform) && hit.normal.y < .6f)
                want = Mathf.Min(want, Mathf.Max(0, (hit.distance - 3) * .8f));
        }
        float spd = car.ForwardSpeed;
        float err = want - spd;
        car.throttle = Mathf.Clamp(err * .4f, -1, 1);
        car.brake = err < -1.5f ? Mathf.Clamp01(-err * .25f) : (want < .3f && spd < 1 ? 1 : 0);
        if (want < .3f && spd < .6f) car.throttle = 0;

        // unstuck: respawn on the lane if blocked for long
        if (spd < .3f && want > 3) stuck += Time.fixedDeltaTime; else stuck = 0;
        if (stuck > 6 || transform.up.y < .3f)
        {
            stuck = 0;
            transform.SetPositionAndRotation(lanePoint + Dir * 8 + Vector3.up * .5f, Quaternion.LookRotation(Dir));
            car.rb.linearVelocity = Vector3.zero; car.rb.angularVelocity = Vector3.zero;
        }
    }
}
