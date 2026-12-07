# PyInstaller: pyinstaller iraq-weather.spec  (يبني مجلد dist/IraqWeather)
a = Analysis(["main.py"], pathex=["."], datas=[("assets", "assets")],
             excludes=["tkinter", "matplotlib", "PySide6.QtWebEngineCore", "PySide6.QtQml", "PySide6.QtQuick",
                       "PySide6.Qt3DCore", "PySide6.QtMultimedia", "PySide6.QtPdf"])
pyz = PYZ(a.pure)
exe = EXE(pyz, a.scripts, [], exclude_binaries=True, name="IraqWeather", console=False)
coll = COLLECT(exe, a.binaries, a.datas, name="IraqWeather")
