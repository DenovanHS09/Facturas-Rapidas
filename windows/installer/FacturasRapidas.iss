#ifndef AppVersion
  #define AppVersion "0.3.0"
#endif

[Setup]
AppId={{6EAB98D2-1C43-4F93-A5D2-86A3B4B5D2F1}
AppName=Facturas Rápidas
AppVersion={#AppVersion}
AppPublisher=Facturas Rápidas
DefaultDirName={autopf}\Facturas Rápidas
DefaultGroupName=Facturas Rápidas
UninstallDisplayIcon={app}\FacturasRapidas.Windows.exe
SetupIconFile=..\FacturasRapidas.Windows\Assets\FacturasRapidas.ico
OutputDir=..\..\artifacts
OutputBaseFilename=FacturasRapidas-Setup-{#AppVersion}
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
PrivilegesRequired=admin
ArchitecturesAllowed=x86 x64
CloseApplications=yes
RestartApplications=no
DisableProgramGroupPage=yes
VersionInfoVersion=0.3.0.0
VersionInfoCompany=Facturas Rápidas
VersionInfoDescription=Instalador y actualizador de Facturas Rápidas

[Dirs]
Name: "{localappdata}\FacturasRapidas"; Flags: uninsneveruninstall

[Files]
Source: "..\FacturasRapidas.Windows\bin\Release\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\Facturas Rápidas"; Filename: "{app}\FacturasRapidas.Windows.exe"; WorkingDir: "{app}"
Name: "{autodesktop}\Facturas Rápidas"; Filename: "{app}\FacturasRapidas.Windows.exe"; WorkingDir: "{app}"; Tasks: desktopicon

[Tasks]
Name: "desktopicon"; Description: "Crear un acceso directo en el escritorio"; GroupDescription: "Accesos directos:"; Flags: unchecked

[Run]
Filename: "{app}\FacturasRapidas.Windows.exe"; Description: "Abrir Facturas Rápidas"; Flags: postinstall nowait skipifsilent
