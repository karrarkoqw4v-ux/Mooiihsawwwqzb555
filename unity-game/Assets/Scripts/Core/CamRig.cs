using UnityEngine;

// Third-person orbit camera with collision, follows the player on foot or the car being driven.
public class CamRig : MonoBehaviour
{
    public static CamRig I;
    public Transform target;
    public float yaw, pitch = 12f, dist = 4.2f;
    public bool driving;
    Camera cam;
    float shake;
    Vector3 smoothPos;

    void Awake()
    {
        I = this;
        cam = GetComponent<Camera>();
        cam.nearClipPlane = 0.08f; cam.farClipPlane = 700; cam.fieldOfView = 62;
    }

    public void Shake(float a) { shake = Mathf.Max(shake, a); }

    void LateUpdate()
    {
        if (!target) return;
        yaw += Inp.Look.x; pitch = Mathf.Clamp(pitch + Inp.Look.y, -25, 70);
        float d = driving ? 7.5f : dist;
        Vector3 focus = target.position + Vector3.up * (driving ? 1.6f : 1.55f);
        if (driving)
        {
            // auto-align behind the car when not looking around
            var rb = target.GetComponent<Rigidbody>();
            float spd = rb ? rb.linearVelocity.magnitude : 0;
            if (Inp.Look.sqrMagnitude < 0.01f && spd > 2)
                yaw = Mathf.LerpAngle(yaw, target.eulerAngles.y, Time.deltaTime * 2.2f);
            cam.fieldOfView = Mathf.Lerp(cam.fieldOfView, 62 + Mathf.Clamp(spd, 0, 40) * 0.4f, Time.deltaTime * 2);
        }
        else cam.fieldOfView = Mathf.Lerp(cam.fieldOfView, 62, Time.deltaTime * 3);

        Quaternion rot = Quaternion.Euler(pitch, yaw, 0);
        Vector3 back = rot * Vector3.back;
        float hitD = d;
        if (Physics.SphereCast(focus, 0.25f, back, out var hit, d, ~0, QueryTriggerInteraction.Ignore))
        {
            if (!hit.transform.IsChildOf(target)) hitD = Mathf.Max(0.6f, hit.distance - 0.1f);
        }
        Vector3 want = focus + back * hitD;
        smoothPos = Vector3.Lerp(smoothPos == Vector3.zero ? want : smoothPos, want, 1 - Mathf.Exp(-Time.deltaTime * 18));
        transform.position = smoothPos + Random.insideUnitSphere * shake * 0.15f;
        transform.rotation = Quaternion.LookRotation(focus - transform.position);
        shake = Mathf.MoveTowards(shake, 0, Time.deltaTime * 2);
    }
}
