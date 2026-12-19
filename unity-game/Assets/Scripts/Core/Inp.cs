using UnityEngine;

// Unified input: keyboard/mouse, gamepad (legacy axes) and on-screen touch controls.
public static class Inp
{
    public static Vector2 Move;      // x = strafe/steer, y = forward/throttle
    public static Vector2 Look;      // camera delta (degrees per frame)
    public static bool Sprint, Jump, Brake;
    static bool interact, vehicle, menu, horn;

    // Touch UI writes into these
    public static Vector2 TouchMove, TouchLook;
    public static bool TouchSprint, TouchJump;

    public static bool Interact => Take(ref interact);
    public static bool Vehicle => Take(ref vehicle);
    public static bool Menu => Take(ref menu);
    public static bool Horn => Take(ref horn);

    static bool Take(ref bool b) { bool v = b; b = false; return v; }

    public static void Press(string what)
    {
        switch (what)
        {
            case "interact": interact = true; break;
            case "vehicle": vehicle = true; break;
            case "menu": menu = true; break;
            case "horn": horn = true; break;
        }
    }

    public static bool UiOpen;

    public static void Poll()
    {
        Vector2 kb = new Vector2(
            (Input.GetKey(KeyCode.D) || Input.GetKey(KeyCode.RightArrow) ? 1 : 0) - (Input.GetKey(KeyCode.A) || Input.GetKey(KeyCode.LeftArrow) ? 1 : 0),
            (Input.GetKey(KeyCode.W) || Input.GetKey(KeyCode.UpArrow) ? 1 : 0) - (Input.GetKey(KeyCode.S) || Input.GetKey(KeyCode.DownArrow) ? 1 : 0));
        Move = kb.sqrMagnitude > 0 ? kb.normalized : TouchMove;
        Look = TouchLook;
        TouchLook = Vector2.zero;
        if (Input.GetMouseButton(1)) Look += new Vector2(Input.GetAxis("Mouse X"), -Input.GetAxis("Mouse Y")) * 3f;
        Sprint = Input.GetKey(KeyCode.LeftShift) || TouchSprint;
        Jump = Input.GetKey(KeyCode.Space) || TouchJump;
        Brake = Jump;
        if (UiOpen) { Move = Vector2.zero; Look = Vector2.zero; Jump = false; }
        if (Input.GetKeyDown(KeyCode.E)) interact = true;
        if (Input.GetKeyDown(KeyCode.F)) vehicle = true;
        if (Input.GetKeyDown(KeyCode.Escape) || Input.GetKeyDown(KeyCode.Tab)) menu = true;
        if (Input.GetKeyDown(KeyCode.H)) horn = true;
    }
}
