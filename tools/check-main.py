"""Run from any directory with Python 3 and JDK 21. No Minecraft downloads."""
import json
from pathlib import Path
import re
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/com/zhonz/moreenchantments"
RES = ROOT / "src/main/resources"
MOD = "zhonz_more_enchantments"


def read(path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


def check_resources():
    definitions = {p.stem: read(p) for p in (RES / "data" / MOD / "enchantment").glob("*.json")}
    if len(definitions) != 91:
        raise ValueError(f"Expected 91 definitions, found {len(definitions)}")
    package = JAVA / "common/enchant"
    ids = dict(re.findall(r'public static final String (\w+) = "(\w+)";',
                          (package / "EnchantIds.java").read_text(encoding="utf-8")))
    keys = dict(re.findall(r'ResourceKey<Enchantment> (\w+) = define\(EnchantIds\.(\w+)\);',
                           (package / "EnchantmentKeys.java").read_text(encoding="utf-8")))
    if len(ids) != len(definitions) or set(ids.values()) != set(definitions):
        raise ValueError(f"EnchantIds differs from data: {set(definitions) ^ set(ids.values())}")
    if keys != {name: name for name in ids}:
        raise ValueError("EnchantmentKeys must reference the corresponding EnchantIds constants")
    for locale in ("zh_cn", "en_us"):
        lang = read(RES / "assets" / MOD / "lang" / f"{locale}.json")
        for identifier, data in definitions.items():
            key = f"enchantment.{MOD}.{identifier}"
            if data["description"].get("translate") != key or not lang.get(key):
                raise ValueError(f"{locale}: {key}")
    print("91 enchantment definitions, Java keys and names OK", flush=True)


def check_defense():
    with tempfile.TemporaryDirectory() as tmp:
        runner = Path(tmp) / "CheckDefense.java"
        runner.write_text("""
import com.zhonz.moreenchantments.command.test.*;
class CheckDefense {
    public static void main(String[] args) {
        var result = new TestKit.Runner(System.out::println, false)
                .run(java.util.List.of(DefenseSuite.suite()), "");
        System.out.println(result.line());
        if (!result.green() || result.skip != 0 || result.pass == 0) System.exit(1);
    }
}
""", encoding="utf-8")
        subprocess.run(["javac", "--release", "21", "-encoding", "UTF-8", "-d", tmp,
                        JAVA / "event/DefenseRules.java", JAVA / "command/test/TestKit.java",
                        JAVA / "command/test/DefenseSuite.java", runner], check=True)
        subprocess.run(["java", "-cp", tmp, "CheckDefense"], check=True)


if __name__ == "__main__":
    check_resources()
    check_defense()
