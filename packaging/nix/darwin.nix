{ lib, stdenvNoCC, fetchurl, _7zz, release }:
let
  asset = release.darwin.${stdenvNoCC.hostPlatform.system};
in
stdenvNoCC.mkDerivation {
  pname = "noctone";
  inherit (release) version;
  src = fetchurl { inherit (asset) url hash; };
  # The DMG is HFS+. 7zz keeps the runtime's symlinks with -snld.
  nativeBuildInputs = [ _7zz ];
  unpackPhase = ''
    runHook preUnpack
    7zz x -snld -y -ounpacked "$src" > /dev/null
    # Extended attributes come out as file:attribute files, which the signature does not cover.
    find unpacked -name '*:com.apple.*' -delete
    runHook postUnpack
  '';
  dontConfigure = true;
  dontBuild = true;
  # Stripping or patching would invalidate the bundle's signature.
  dontFixup = true;
  installPhase = ''
    runHook preInstall
    mkdir -p $out/Applications $out/bin
    cp -R unpacked/Noctone/Noctone.app $out/Applications/
    # The jpackage launcher finds its runtime relative to its own path, so it is called rather than linked.
    cat > $out/bin/noctone <<SH
    #!/bin/sh
    exec "$out/Applications/Noctone.app/Contents/MacOS/Noctone" "\$@"
    SH
    chmod +x $out/bin/noctone
    runHook postInstall
  '';
  meta = {
    description = "YouTube Music desktop client";
    homepage = "https://github.com/chisefrk/musikita";
    license = lib.licenses.gpl3;
    platforms = [ "aarch64-darwin" "x86_64-darwin" ];
    sourceProvenance = [ lib.sourceTypes.binaryNativeCode ];
    mainProgram = "noctone";
  };
}
