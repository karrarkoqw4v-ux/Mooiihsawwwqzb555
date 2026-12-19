using System.IO;
using UnityEditor;
using UnityEditor.Build;
using UnityEditor.Build.Reporting;
using UnityEditor.SceneManagement;
using UnityEngine;
using UnityEngine.Rendering;
using UnityEngine.Rendering.Universal;

// Sets up the whole project from code (URP asset, base materials, scene, player settings) and builds the APK.
// Used by GitHub Actions (GameCI) via -executeMethod / buildMethod: BuildScript.BuildAndroid
public static class BuildScript
{
    const string Settings = "Assets/Settings";
    const string BaseMats = "Assets/Resources/Base";
    const string ScenePath = "Assets/Scenes/Main.unity";

    [MenuItem("Baghdad/1 - Setup Project")]
    public static void Setup()
    {
        Dir(Settings); Dir(BaseMats); Dir("Assets/Scenes"); Dir("Assets/Resources/Characters");
        SetupInputHandler();
        var urp = SetupURP();
        SetupMaterials();
        CharacterImporter.BuildCharacterPrefabs();
        SetupScene();
        SetupPlayer();
        AssetDatabase.SaveAssets();
        AssetDatabase.Refresh();
        Debug.Log("[Baghdad] Project setup complete. URP = " + (urp ? urp.name : "null"));
    }

    static void Dir(string p) { if (!Directory.Exists(p)) Directory.CreateDirectory(p); AssetDatabase.Refresh(); }

    static void SetupInputHandler()
    {
        // the game uses the legacy Input Manager (works on touch + keyboard + gamepad)
        var assets = AssetDatabase.LoadAllAssetsAtPath("ProjectSettings/ProjectSettings.asset");
        if (assets == null || assets.Length == 0) return;
        var so = new SerializedObject(assets[0]);
        var prop = so.FindProperty("activeInputHandler");
        if (prop != null && prop.intValue != 0) { prop.intValue = 0; so.ApplyModifiedPropertiesWithoutUndo(); }
    }

    static UniversalRenderPipelineAsset SetupURP()
    {
        string path = Settings + "/URP.asset", rpath = Settings + "/URP_Renderer.asset";
        var urp = AssetDatabase.LoadAssetAtPath<UniversalRenderPipelineAsset>(path);
        if (!urp)
        {
            var rd = ScriptableObject.CreateInstance<UniversalRendererData>();
            rd.postProcessData = AssetDatabase.LoadAssetAtPath<PostProcessData>("Packages/com.unity.render-pipelines.universal/Runtime/Data/PostProcessData.asset");
            AssetDatabase.CreateAsset(rd, rpath);
            urp = UniversalRenderPipelineAsset.Create(rd);
            AssetDatabase.CreateAsset(urp, path);
        }
        urp.shadowDistance = 70;
        urp.shadowCascadeCount = 2;
        urp.mainLightShadowmapResolution = 2048;
        urp.supportsSoftShadows = true;
        urp.msaaSampleCount = 1;
        urp.renderScale = 1f;
        urp.supportsHDR = true;
        urp.maxAdditionalLightsCount = 8;
        EditorUtility.SetDirty(urp);
        GraphicsSettings.defaultRenderPipeline = urp;
        int cur = QualitySettings.GetQualityLevel();
        for (int i = 0; i < QualitySettings.names.Length; i++)
        {
            QualitySettings.SetQualityLevel(i, false);
            QualitySettings.renderPipeline = urp;
        }
        QualitySettings.SetQualityLevel(cur, false);
        return urp;
    }

    static void SaveMat(string name, Material m)
    {
        string p = BaseMats + "/" + name + ".mat";
        var old = AssetDatabase.LoadAssetAtPath<Material>(p);
        if (old) AssetDatabase.DeleteAsset(p);
        AssetDatabase.CreateAsset(m, p);
    }

    static void SetupMaterials()
    {
        var lit = Shader.Find("Universal Render Pipeline/Lit");
        var unlit = Shader.Find("Universal Render Pipeline/Unlit");
        var part = Shader.Find("Universal Render Pipeline/Particles/Unlit");
        var sky = Shader.Find("Skybox/Procedural");
        var text = Shader.Find("GUI/Text Shader");

        var m = new Material(lit); m.enableInstancing = true; SaveMat("Lit", m);

        var e = new Material(lit); e.EnableKeyword("_EMISSION"); e.SetColor("_EmissionColor", Color.black);
        e.globalIlluminationFlags = MaterialGlobalIlluminationFlags.None; e.enableInstancing = true; SaveMat("LitEmissive", e);

        var t = new Material(lit);
        t.SetFloat("_Surface", 1); t.SetFloat("_Blend", 0);
        t.SetFloat("_SrcBlend", (float)BlendMode.SrcAlpha); t.SetFloat("_DstBlend", (float)BlendMode.OneMinusSrcAlpha); t.SetFloat("_ZWrite", 0);
        t.EnableKeyword("_SURFACE_TYPE_TRANSPARENT"); t.renderQueue = (int)RenderQueue.Transparent;
        t.SetOverrideTag("RenderType", "Transparent");
        SaveMat("LitTransparent", t);

        SaveMat("Unlit", new Material(unlit));

        var p = new Material(part);
        p.SetFloat("_Surface", 1); p.SetFloat("_Blend", 0);
        p.SetFloat("_SrcBlend", (float)BlendMode.SrcAlpha); p.SetFloat("_DstBlend", (float)BlendMode.OneMinusSrcAlpha); p.SetFloat("_ZWrite", 0);
        p.EnableKeyword("_SURFACE_TYPE_TRANSPARENT"); p.renderQueue = (int)RenderQueue.Transparent;
        SaveMat("Particle", p);

        var s = new Material(sky); s.SetFloat("_SunSize", .04f); s.SetFloat("_AtmosphereThickness", 1f); s.SetFloat("_Exposure", 1.3f);
        SaveMat("Sky", s);
        if (text) SaveMat("Text", new Material(text));
    }

    static void SetupScene()
    {
        var scene = EditorSceneManager.NewScene(NewSceneSetup.EmptyScene, NewSceneMode.Single);
        // The game builds itself at runtime (Game.Boot). One marker object keeps the scene non-empty.
        new GameObject("Bootstrap (world is generated at runtime)");
        EditorSceneManager.SaveScene(scene, ScenePath);
        EditorBuildSettings.scenes = new[] { new EditorBuildSettingsScene(ScenePath, true) };
    }

    static void SetupPlayer()
    {
        PlayerSettings.companyName = "IraqStudio";
        PlayerSettings.productName = "مدينة بغداد";
        PlayerSettings.bundleVersion = "0.1.0";
        PlayerSettings.colorSpace = ColorSpace.Linear;
        PlayerSettings.SetApplicationIdentifier(NamedBuildTarget.Android, "com.iraqstudio.baghdadcity");
        PlayerSettings.SetScriptingBackend(NamedBuildTarget.Android, ScriptingImplementation.IL2CPP);
        PlayerSettings.Android.targetArchitectures = AndroidArchitecture.ARM64;
        PlayerSettings.Android.minSdkVersion = AndroidSdkVersions.AndroidApiLevel26;
        PlayerSettings.defaultInterfaceOrientation = UIOrientation.AutoRotation;
        PlayerSettings.allowedAutorotateToPortrait = false;
        PlayerSettings.allowedAutorotateToPortraitUpsideDown = false;
        PlayerSettings.allowedAutorotateToLandscapeLeft = true;
        PlayerSettings.allowedAutorotateToLandscapeRight = true;
        PlayerSettings.Android.startInFullscreen = true;
        PlayerSettings.SetUseDefaultGraphicsAPIs(BuildTarget.Android, false);
        PlayerSettings.SetGraphicsAPIs(BuildTarget.Android, new[] { GraphicsDeviceType.Vulkan, GraphicsDeviceType.OpenGLES3 });
        var icon = MakeIcon();
        if (icon) PlayerSettings.SetIcons(NamedBuildTarget.Unknown, new[] { icon }, IconKind.Any);
    }

    static Texture2D MakeIcon()
    {
        const string p = "Assets/Settings/Icon.png";
        if (!File.Exists(p))
        {
            var t = new Texture2D(256, 256);
            for (int y = 0; y < 256; y++)
                for (int x = 0; x < 256; x++)
                {
                    Color sky = Color.Lerp(new Color(.95f, .55f, .2f), new Color(.2f, .25f, .5f), y / 255f);
                    // skyline silhouette
                    int b = (x / 32) % 4; float h = new[] { 90, 150, 120, 180 }[b] + (x % 32 < 4 ? -20 : 0);
                    bool dome = Mathf.Pow((x - 128) / 40f, 2) + Mathf.Pow((y - 120) / 40f, 2) < 1 && y > 120;
                    t.SetPixel(x, y, y < h || dome ? new Color(.1f, .08f, .12f) : sky);
                }
            File.WriteAllBytes(p, t.EncodeToPNG());
            AssetDatabase.ImportAsset(p);
        }
        return AssetDatabase.LoadAssetAtPath<Texture2D>(p);
    }

    static string Arg(string name, string def)
    {
        var a = System.Environment.GetCommandLineArgs();
        for (int i = 0; i < a.Length - 1; i++) if (a[i] == name) return a[i + 1];
        return def;
    }

    public static void BuildAndroid()
    {
        try
        {
            Setup();
            string outPath = Arg("-customBuildPath", "build/Android/BaghdadCity.apk");
            if (!outPath.EndsWith(".apk")) outPath = Path.Combine(outPath, "BaghdadCity.apk");
            Directory.CreateDirectory(Path.GetDirectoryName(outPath));
            EditorUserBuildSettings.buildAppBundle = false;
            var opts = new BuildPlayerOptions
            {
                scenes = new[] { ScenePath },
                locationPathName = outPath,
                target = BuildTarget.Android,
                targetGroup = BuildTargetGroup.Android,
                options = BuildOptions.None
            };
            var report = BuildPipeline.BuildPlayer(opts);
            Debug.Log($"[Baghdad] Build result: {report.summary.result}, size {report.summary.totalSize / 1048576f:0.0} MB, errors {report.summary.totalErrors}, path {outPath}");
            EditorApplication.Exit(report.summary.result == BuildResult.Succeeded ? 0 : 1);
        }
        catch (System.Exception e)
        {
            Debug.LogException(e);
            EditorApplication.Exit(1);
        }
    }
}
