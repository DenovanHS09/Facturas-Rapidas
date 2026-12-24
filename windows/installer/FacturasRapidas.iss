#ifndef AppVersion
  #define AppVersion "0.3.0"
#endif

[Setup]
AppId={{6EAB98D2-1C43-4F93-A5D2-86A3B4B5D2F1}
AppName=Facturas Rápidas
AppVersion={#AppVersion}
AppPublisher=Facturas Rápidas
AppComments=Aplicación local de facturación para gestionar facturas, ofertas, comprobantes C3, clientes y productos, y generar documentos PDF.
AppContact=Soporte de Facturas Rápidas
AppPublisherURL=https://github.com/DenovanHS09/Facturas-Rapidas
AppSupportURL=https://github.com/DenovanHS09/Facturas-Rapidas/issues
AppUpdatesURL=https://github.com/DenovanHS09/Facturas-Rapidas/releases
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
VersionInfoVersion={#AppVersion}.0
VersionInfoCompany=Facturas Rápidas
VersionInfoDescription=Instalador de Facturas Rápidas

[Languages]
Name: "spanish"; MessagesFile: "compiler:Languages\Spanish.isl"

[Messages]
WelcomeLabel1=Bienvenido al asistente de instalación de Facturas Rápidas
WelcomeLabel2=Esta aplicación permite crear y organizar facturas, ofertas y comprobantes C3, administrar clientes y productos, y generar documentos PDF. Funciona de forma local y conserva la información en este equipo.\n\nEl paquete incluye la edición de escritorio para Windows de 32 bits.
FinishedHeadingLabel=Instalación de Facturas Rápidas completada
FinishedLabel=Facturas Rápidas está instalada. Puede abrirla desde el acceso directo creado. Sus documentos y datos se guardan localmente en este equipo.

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
