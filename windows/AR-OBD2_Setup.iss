; ============================================================================
; AR-OBD2 — Inno Setup Kurulum Sihirbazi
; ----------------------------------------------------------------------------
; Kurulum:  Output\AR-OBD2_Setup-<version>.exe
; Cikis yolu Inno Setup 6 dilinde: OutputBaseFilename
; ============================================================================
#define MyAppName "AR-OBD2"
#define MyAppVersion "2.1.0"
#define MyAppPublisher "AR-OBD2"
#define MyAppExeName "AR-OBD2.exe"

[Setup]
AppId={{6E6D2F5E-8A2B-4C44-A1B9-0A0BD2000001}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
AppPublisher={#MyAppPublisher}
DefaultDirName={autopf}\AR-OBD2
DefaultGroupName={#MyAppName}
DisableProgramGroupPage=yes
OutputDir=Output
OutputBaseFilename=AR-OBD2-Setup-{#MyAppVersion}
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
SetupIconFile=..\assets\ar_obd2_icon.ico
UninstallDisplayIcon={app}\{#MyAppExeName}
ArchitecturesInstallIn64BitMode=x64compatible

[Languages]
Name: "turkish"; MessagesFile: "compiler:Languages\Turkish.isl"
Name: "german";  MessagesFile: "compiler:Languages\German.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"; Flags: unchecked

[Files]
Source: "..\dist\AR-OBD2.exe"; DestDir: "{app}"; Flags: ignoreversion
; Assets klasoru (gömülü veritabani exe icinde oldugundan opsiyoneldir ama kopyalanir)
Source: "..\assets\*"; DestDir: "{app}\assets"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"
Name: "{group}\{cm:UninstallProgram,{#MyAppName}}"; Filename: "{uninstallexe}"
Name: "{autodesktop}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"; Tasks: desktopicon

[Run]
Filename: "{app}\{#MyAppExeName}"; Description: "{cm:LaunchProgram,{#StringChange(MyAppName, '&', '&&')}}"; Flags: nowait postinstall skipifsilent

[Registry]
Root: HKCU; Subkey: "Software\Microsoft\Windows\CurrentVersion\Run"; ValueType: none; Flags: uninsdeletekey
