using System.IO;
using System.Linq;
using UnityEditor;
using UnityEditor.Animations;
using UnityEngine;

// Import pipeline for realistic characters made in Blender / Mixamo / MetaHuman exports (FBX):
//  - Assets/Import/Characters/Male*.fbx, Female*.fbx  -> Humanoid rig, prefab in Resources/Characters
//  - Assets/Import/Animations/*.fbx (idle, walk, run, sit, drive) -> Humanoid clips, looped
//  - An AnimatorController (Speed / Sit / Drive) is generated and assigned automatically.
// When these prefabs exist, Human.Build() uses them instead of the procedural body.
public class CharacterImporter : AssetPostprocessor
{
    const string CharDir = "Assets/Import/Characters";
    const string AnimDir = "Assets/Import/Animations";
    const string OutDir = "Assets/Resources/Characters";

    void OnPreprocessModel()
    {
        var mi = (ModelImporter)assetImporter;
        if (assetPath.StartsWith(CharDir) || assetPath.StartsWith(AnimDir))
        {
            mi.animationType = ModelImporterAnimationType.Human;
            mi.avatarSetup = ModelImporterAvatarSetup.CreateFromThisModel;
            mi.materialImportMode = ModelImporterMaterialImportMode.ImportStandard;
            mi.importBlendShapes = true; // facial expressions / visemes
            mi.isReadable = false;
        }
    }

    void OnPreprocessAnimation()
    {
        if (!assetPath.StartsWith(AnimDir)) return;
        var mi = (ModelImporter)assetImporter;
        var clips = mi.defaultClipAnimations;
        string n = Path.GetFileNameWithoutExtension(assetPath).ToLowerInvariant();
        bool loop = n.Contains("idle") || n.Contains("walk") || n.Contains("run") || n.Contains("sit") || n.Contains("drive");
        foreach (var c in clips) { c.loopTime = loop; c.lockRootRotation = true; c.lockRootHeightY = true; c.lockRootPositionXZ = true; c.keepOriginalPositionY = true; }
        mi.clipAnimations = clips;
    }

    static AnimationClip FindClip(string key)
    {
        if (!Directory.Exists(AnimDir)) return null;
        foreach (var f in Directory.GetFiles(AnimDir, "*.fbx"))
        {
            if (!Path.GetFileNameWithoutExtension(f).ToLowerInvariant().Contains(key)) continue;
            var clip = AssetDatabase.LoadAllAssetsAtPath(f).OfType<AnimationClip>().FirstOrDefault(c => !c.name.StartsWith("__preview__"));
            if (clip) return clip;
        }
        return null;
    }

    [MenuItem("Baghdad/2 - Build Character Prefabs")]
    public static void BuildCharacterPrefabs()
    {
        if (!Directory.Exists(CharDir)) return;
        var models = Directory.GetFiles(CharDir, "*.fbx");
        if (models.Length == 0) return;
        if (!Directory.Exists(OutDir)) Directory.CreateDirectory(OutDir);

        string ctrlPath = OutDir + "/Humanoid.controller";
        var ctrl = AnimatorController.CreateAnimatorControllerAtPath(ctrlPath);
        ctrl.AddParameter("Speed", AnimatorControllerParameterType.Float);
        ctrl.AddParameter("Sit", AnimatorControllerParameterType.Bool);
        ctrl.AddParameter("Drive", AnimatorControllerParameterType.Bool);
        var sm = ctrl.layers[0].stateMachine;
        var loco = ctrl.CreateBlendTreeInController("Locomotion", out var tree, 0);
        tree.blendParameter = "Speed";
        var idle = FindClip("idle"); var walk = FindClip("walk"); var run = FindClip("run");
        if (idle) tree.AddChild(idle, 0f);
        if (walk) tree.AddChild(walk, 1.4f);
        if (run) tree.AddChild(run, 5.5f);
        void Pose(string name, string clipKey, string param)
        {
            var clip = FindClip(clipKey); if (!clip) return;
            var st = sm.AddState(name); st.motion = clip;
            var to = sm.AddAnyStateTransition(st); to.AddCondition(AnimatorConditionMode.If, 0, param); to.duration = .2f; to.canTransitionToSelf = false;
            var back = st.AddTransition(loco); back.AddCondition(AnimatorConditionMode.IfNot, 0, param); back.duration = .2f;
        }
        Pose("Sit", "sit", "Sit");
        Pose("Drive", "drive", "Drive");

        foreach (var f in models)
        {
            string n = Path.GetFileNameWithoutExtension(f);
            string outName = n.ToLowerInvariant().StartsWith("female") ? "Female" : "Male";
            var model = AssetDatabase.LoadAssetAtPath<GameObject>(f);
            if (!model) continue;
            var inst = (GameObject)PrefabUtility.InstantiatePrefab(model);
            var anim = inst.GetComponent<Animator>();
            if (!anim) anim = inst.AddComponent<Animator>();
            anim.runtimeAnimatorController = ctrl; anim.applyRootMotion = false;
            anim.cullingMode = AnimatorCullingMode.CullUpdateTransforms;
            PrefabUtility.SaveAsPrefabAsset(inst, OutDir + "/" + outName + ".prefab");
            Object.DestroyImmediate(inst);
        }
        AssetDatabase.SaveAssets();
        Debug.Log($"[Baghdad] Built {models.Length} character prefab(s).");
    }
}
