#define MyAppName "ꆈꌠꉙ AI"
#define MyAppVersion "1.0.0"
#define MyAppPublisher "泸沽实验三班"
#define MyAppExeName "nuosuhxop-ai.exe"

[Setup]
AppId={{B97C9F13-93A6-4F8E-8A51-100000000001}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
AppPublisher={#MyAppPublisher}
AppComments=从Android 17开始，建设现代彝语技术语言体系。
DefaultDirName={autopf}\nuosuhxop AI
DefaultGroupName=nuosuhxop AI
OutputDir=installer_output
OutputBaseFilename=nuosuhxop-ai-setup-1.0.0
ArchitecturesInstallIn64BitMode=x64
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
UninstallDisplayName={#MyAppName}
UninstallPublisher={#MyAppPublisher}

[Languages]
Name: "chinesesimp"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "创建桌面快捷方式"; GroupDescription: "附加任务："

[Files]
Source: "dist\nuosuhxop-ai\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\ꆈꌠꉙ AI"; Filename: "{app}\{#MyAppExeName}"
Name: "{autodesktop}\ꆈꌠꉙ AI"; Filename: "{app}\{#MyAppExeName}"; Tasks: desktopicon

[Run]
Filename: "{app}\{#MyAppExeName}"; Description: "启动 ꆈꌠꉙ AI"; Flags: postinstall nowait skipifsilent
