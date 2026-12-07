#!/usr/bin/env python3
"""Scaffold forge-* and neoforge-* Gradle modules for 1.21.1, 26.1.2, 26.2, and 26.3."""
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
BQ = ROOT.parent / "BarelyQuesting"

MOD_ID = "barelytinkered"
MOD_NAME = "Barely Tinkered"
MOD_VERSION = "2026.12.1"
MOD_GROUP = "com.itmecasey.barelytinkered"
MOD_LICENSE = "MIT"
MOD_AUTHORS = "ItMeCasey"
MOD_DESC = "A smeltery-free, worldgen-free modular tools, weapons, ranged gear, and armor mod with 4 workstations, alloy blending, 12 socket augments, and dynamic material tinting."

VERSIONS = {
    "1.21.1": {
        "java": 21,
        "forge": "52.1.21",
        "neo": "21.1.265",
        "neo_range": "[21.1,)",
        "mc_range": "[1.21.1,1.22)",
        "fg": "[6.0.47,6.2)",
        "wrapper_src": "forge-1.21.1",
    },
    "26.1.2": {
        "java": 25,
        "forge": "64.1.6",
        "neo": "26.1.2.125",
        "neo_range": "[26.1.2.125,)",
        "mc_range": "[26.1.2,26.2)",
        "fg": "[7.0.17,8)",
        "wrapper_src": "neoforge-26.2",
    },
    "26.2": {
        "java": 25,
        "forge": "65.1.6",
        "neo": "26.2.0.93",
        "neo_range": "[26.2.0.93,)",
        "mc_range": "[26.2,26.9)",
        "fg": "[7.0.17,8)",
        "wrapper_src": "neoforge-26.2",
    },
    "26.3": {
        "java": 25,
        "forge": "66.1.5",
        "neo": "26.3.0.101",
        "neo_range": "[26.3.0.101,)",
        "mc_range": "[26.3,26.9)",
        "fg": "[7.0.17,8)",
        "wrapper_src": "neoforge-26.2",
    },
}


def copy_wrapper(dst: Path, src_layer: str):
    src = BQ / src_layer
    (dst / "gradle" / "wrapper").mkdir(parents=True, exist_ok=True)
    for f in ("gradlew", "gradlew.bat"):
        shutil.copy2(src / f, dst / f)
    for f in ("gradle-wrapper.jar", "gradle-wrapper.properties"):
        shutil.copy2(src / "gradle" / "wrapper" / f, dst / "gradle" / "wrapper" / f)


def write_forge(mc: str, cfg: dict):
    d = ROOT / f"forge-{mc}"
    d.mkdir(parents=True, exist_ok=True)
    copy_wrapper(d, cfg["wrapper_src"])

    (d / "settings.gradle").write_text(
        f"pluginManagement {{\n"
        f"    repositories {{\n"
        f"        maven {{ url = 'https://maven.minecraftforge.net/' }}\n"
        f"        gradlePluginPortal()\n"
        f"        mavenCentral()\n"
        f"    }}\n"
        f"}}\n\n"
        f"rootProject.name = '{MOD_ID}-forge-{mc}'\n",
        encoding="utf-8",
    )

    extra_props = (
        f"mapping_channel=official\nmapping_version={mc}\n"
        if mc == "1.21.1"
        else "net.minecraftforge.gradle.merge-source-sets=true\n"
    )
    (d / "gradle.properties").write_text(
        f"org.gradle.jvmargs=-Xmx3G\n"
        f"org.gradle.daemon=false\n\n"
        f"minecraft_version={mc}\n"
        f"forge_version={cfg['forge']}\n"
        f"{extra_props}\n"
        f"mod_id={MOD_ID}\n"
        f"mod_name={MOD_NAME}\n"
        f"mod_version={MOD_VERSION}\n"
        f"mod_group={MOD_GROUP}\n"
        f"mod_license={MOD_LICENSE}\n"
        f"mod_authors={MOD_AUTHORS}\n"
        f"mod_description={MOD_DESC}\n",
        encoding="utf-8",
    )

    if mc == "1.21.1":
        build_gradle = f"""plugins {{
    id 'java-library'
    id 'idea'
    id 'net.minecraftforge.gradle' version '{cfg['fg']}'
}}

base.archivesName = "${{mod_id}}-forge-mc${{minecraft_version}}"
version = mod_version
group = mod_group

java {{
    toolchain.languageVersion = JavaLanguageVersion.of({cfg['java']})
}}

sourceSets {{
    main {{
        java.srcDir '../version-{mc}/src/main/java'
        java.srcDir '../common/src/main/java'
        if (project.hasProperty('devTools')) {{ java.srcDir '../common/src/dev/java'; java.srcDir '../version-{mc}/src/dev/java' }}
        resources.srcDir '../version-{mc}/src/main/resources'
        resources.srcDir '../common/src/main/resources'
    }}
}}

sourceSets.main.output.resourcesDir = sourceSets.main.java.destinationDirectory.get().asFile

minecraft {{
    mappings channel: mapping_channel, version: mapping_version
    reobf = false
    copyIdeResources = true

    runs {{
        configureEach {{
            workingDirectory project.file('run')
            property 'eventbus.api.strictRuntimeChecks', 'true'
            mods {{
                "${{mod_id}}" {{
                    source sourceSets.main
                }}
            }}
        }}
        client {{}}
        server {{
            args '--nogui'
        }}
    }}
}}

repositories {{
    mavenCentral()
    maven {{
        name = 'Forge'
        url = 'https://maven.minecraftforge.net'
    }}
}}

dependencies {{
    minecraft "net.minecraftforge:forge:${{minecraft_version}}-${{forge_version}}"
}}

var generateModMetadata = tasks.register('generateModMetadata', ProcessResources) {{
    var replaceProperties = [
        minecraft_version: minecraft_version, forge_version: forge_version,
        mod_id: mod_id, mod_name: mod_name, mod_license: mod_license, mod_version: mod_version,
        mod_authors: mod_authors, mod_description: mod_description,
    ]
    inputs.properties replaceProperties
    expand replaceProperties
    from 'src/main/templates'
    into 'build/generated/sources/modMetadata'
}}
sourceSets.main.resources.srcDir generateModMetadata

sourceSets.test.java.srcDir '../common/src/test/java'
sourceSets.test.resources.srcDir '../common/src/test/resources'
repositories {{ mavenCentral() }}
dependencies {{
    testImplementation platform("org.junit:junit-bom:5.11.4")
    testImplementation "org.junit.jupiter:junit-jupiter"
    testRuntimeOnly "org.junit.platform:junit-platform-launcher"
    testImplementation "com.google.code.gson:gson:2.11.0"
}}
tasks.withType(Test).configureEach {{ useJUnitPlatform() }}
"""
    else:
        build_gradle = f"""plugins {{
    id 'java-library'
    id 'idea'
    id 'net.minecraftforge.gradle' version '{cfg['fg']}'
}}

base.archivesName = "${{mod_id}}-forge-mc${{minecraft_version}}"
version = mod_version
group = mod_group

java {{
    toolchain.languageVersion = JavaLanguageVersion.of({cfg['java']})
}}

sourceSets {{
    main {{
        java.srcDir '../version-{mc}/src/main/java'
        java.srcDir '../common/src/main/java'
        if (project.hasProperty('devTools')) {{ java.srcDir '../common/src/dev/java'; java.srcDir '../version-{mc}/src/dev/java' }}
        resources.srcDir '../version-{mc}/src/main/resources'
        resources.srcDir '../common/src/main/resources'
    }}
}}

minecraft {{
    runs {{
        configureEach {{
            workingDir = layout.projectDirectory.dir('run')
            systemProperty 'eventbus.api.strictRuntimeChecks', 'true'
        }}
        register('client')
        register('server') {{
            args '--nogui'
        }}
    }}
}}

repositories {{
    minecraft.mavenizer(it)
    maven fg.forgeMaven
    maven fg.minecraftLibsMaven
    mavenCentral()
}}

dependencies {{
    implementation minecraft.dependency("net.minecraftforge:forge:${{minecraft_version}}-${{forge_version}}")
}}

var generateModMetadata = tasks.register('generateModMetadata', ProcessResources) {{
    var replaceProperties = [
        minecraft_version: minecraft_version, forge_version: forge_version,
        mod_id: mod_id, mod_name: mod_name, mod_license: mod_license, mod_version: mod_version,
        mod_authors: mod_authors, mod_description: mod_description,
    ]
    inputs.properties replaceProperties
    expand replaceProperties
    from 'src/main/templates'
    into 'build/generated/sources/modMetadata'
}}
sourceSets.main.resources.srcDir generateModMetadata

sourceSets.test.java.srcDir '../common/src/test/java'
sourceSets.test.resources.srcDir '../common/src/test/resources'
repositories {{ mavenCentral() }}
dependencies {{
    testImplementation platform("org.junit:junit-bom:5.11.4")
    testImplementation "org.junit.jupiter:junit-jupiter"
    testRuntimeOnly "org.junit.platform:junit-platform-launcher"
    testImplementation "com.google.code.gson:gson:2.11.0"
}}
tasks.withType(Test).configureEach {{ useJUnitPlatform() }}
"""
    (d / "build.gradle").write_text(build_gradle, encoding="utf-8")

    meta_dir = d / "src" / "main" / "templates" / "META-INF"
    meta_dir.mkdir(parents=True, exist_ok=True)
    loader_range = "[52,)" if mc == "1.21.1" else "[64,)"
    (meta_dir / "mods.toml").write_text(
        f'modLoader = "javafml"\n'
        f'loaderVersion = "{loader_range}"\n'
        f'license = "${{mod_license}}"\n\n'
        f'[[mods]]\n'
        f'modId = "${{mod_id}}"\n'
        f'version = "${{mod_version}}"\n'
        f'displayName = "${{mod_name}}"\n'
        f'authors = "${{mod_authors}}"\n'
        f"description = '''${{mod_description}}'''\n\n"
        f'[[dependencies.${{mod_id}}]]\n'
        f'modId = "forge"\n'
        f'mandatory = true\n'
        f'versionRange = "{loader_range}"\n'
        f'ordering = "NONE"\n'
        f'side = "BOTH"\n\n'
        f'[[dependencies.${{mod_id}}]]\n'
        f'modId = "minecraft"\n'
        f'mandatory = true\n'
        f'versionRange = "{cfg["mc_range"]}"\n'
        f'ordering = "NONE"\n'
        f'side = "BOTH"\n',
        encoding="utf-8",
    )


def write_neoforge(mc: str, cfg: dict):
    d = ROOT / f"neoforge-{mc}"
    d.mkdir(parents=True, exist_ok=True)
    copy_wrapper(d, cfg["wrapper_src"])

    (d / "settings.gradle").write_text(
        f"pluginManagement {{\n"
        f"    repositories {{\n"
        f"        mavenLocal()\n"
        f"        gradlePluginPortal()\n"
        f"        maven {{ url = 'https://maven.neoforged.net/releases' }}\n"
        f"    }}\n"
        f"}}\n\n"
        f"rootProject.name = '{MOD_ID}-neoforge-{mc}'\n",
        encoding="utf-8",
    )

    (d / "gradle.properties").write_text(
        f"org.gradle.jvmargs=-Xmx3G\n"
        f"org.gradle.daemon=false\n\n"
        f"minecraft_version={mc}\n"
        f"minecraft_version_range={cfg['mc_range']}\n"
        f"neo_version={cfg['neo']}\n"
        f"neo_version_range={cfg['neo_range']}\n"
        f"loader_version_range=[4,)\n\n"
        f"mod_id={MOD_ID}\n"
        f"mod_name={MOD_NAME}\n"
        f"mod_version={MOD_VERSION}\n"
        f"mod_group={MOD_GROUP}\n"
        f"mod_license={MOD_LICENSE}\n"
        f"mod_authors={MOD_AUTHORS}\n"
        f"mod_description={MOD_DESC}\n",
        encoding="utf-8",
    )

    build_gradle = f"""plugins {{
    id 'java-library'
    id 'idea'
    id 'net.neoforged.moddev' version '2.0.148'
}}

version = mod_version
group = mod_group

base {{
    archivesName = "${{mod_id}}-neoforge-mc${{minecraft_version}}"
}}

java.toolchain.languageVersion = JavaLanguageVersion.of({cfg['java']})

sourceSets {{
    main {{
        java.srcDir '../version-{mc}/src/main/java'
        java.srcDir '../common/src/main/java'
        if (project.hasProperty('devTools')) {{ java.srcDir '../common/src/dev/java'; java.srcDir '../version-{mc}/src/dev/java' }}
        resources.srcDir '../version-{mc}/src/main/resources'
        resources.srcDir '../common/src/main/resources'
    }}
    test {{
        java.srcDir '../common/src/test/java'
        resources.srcDir '../common/src/test/resources'
    }}
}}

neoForge {{
    version = neo_version

    runs {{
        configureEach {{
            gameDirectory = layout.projectDirectory.dir('run')
        }}
        client {{
            client()
        }}
        server {{
            server()
            programArgument '--nogui'
        }}
    }}

    mods {{
        "${{mod_id}}" {{
            sourceSet(sourceSets.main)
        }}
    }}
}}

tasks.withType(JavaCompile).configureEach {{
    options.encoding = 'UTF-8'
}}

var generateModMetadata = tasks.register('generateModMetadata', ProcessResources) {{
    var replaceProperties = [
        minecraft_version: minecraft_version, minecraft_version_range: minecraft_version_range,
        neo_version_range: neo_version_range, loader_version_range: loader_version_range,
        mod_id: mod_id, mod_name: mod_name, mod_license: mod_license, mod_version: mod_version,
        mod_authors: mod_authors, mod_description: mod_description,
    ]
    inputs.properties replaceProperties
    expand replaceProperties
    from 'src/main/templates'
    into 'build/generated/sources/modMetadata'
}}
sourceSets.main.resources.srcDir generateModMetadata

repositories {{ mavenCentral() }}
dependencies {{
    testImplementation platform("org.junit:junit-bom:5.11.4")
    testImplementation "org.junit.jupiter:junit-jupiter"
    testRuntimeOnly "org.junit.platform:junit-platform-launcher"
    testImplementation "com.google.code.gson:gson:2.11.0"
}}
tasks.withType(Test).configureEach {{ useJUnitPlatform() }}
"""
    (d / "build.gradle").write_text(build_gradle, encoding="utf-8")

    meta_dir = d / "src" / "main" / "templates" / "META-INF"
    meta_dir.mkdir(parents=True, exist_ok=True)
    (meta_dir / "neoforge.mods.toml").write_text(
        'modLoader="javafml"\n'
        'loaderVersion="${loader_version_range}"\n'
        'license="${mod_license}"\n\n'
        '[[mods]]\n'
        'modId="${mod_id}"\n'
        'version="${mod_version}"\n'
        'displayName="${mod_name}"\n'
        'authors="${mod_authors}"\n'
        "description='''${mod_description}'''\n\n"
        '[[dependencies.${mod_id}]]\n'
        '    modId="neoforge"\n'
        '    type="required"\n'
        '    versionRange="${neo_version_range}"\n'
        '    ordering="NONE"\n'
        '    side="BOTH"\n\n'
        '[[dependencies.${{mod_id}}]]\n'.replace('${{mod_id}}', '${mod_id}') +
        '    modId="minecraft"\n'
        '    type="required"\n'
        '    versionRange="${minecraft_version_range}"\n'
        '    ordering="NONE"\n'
        '    side="BOTH"\n',
        encoding="utf-8",
    )


def main():
    for mc, cfg in VERSIONS.items():
        write_forge(mc, cfg)
        write_neoforge(mc, cfg)
    print("Scaffolded all 8 forge/neoforge modules.")


if __name__ == "__main__":
    main()
