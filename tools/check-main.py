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
    effects = JAVA / "enchantment/effect"
    expected = {"".join(word.title() for word in key.split("_")) + "Effect" for key in definitions}
    actual = {file.stem for file in effects.glob("*Effect.java")}
    if expected != actual:
        raise ValueError(f"Effect files differ from enchantment ids: {expected ^ actual}")
    for name in expected:
        source = (effects / (name + ".java")).read_text(encoding="utf-8")
        if f"public final class {name} " not in source or "public static " not in source:
            raise ValueError(f"Missing effect implementation in {name}.java")
    for locale in ("zh_cn", "en_us"):
        lang = read(RES / "assets" / MOD / "lang" / f"{locale}.json")
        for identifier, data in definitions.items():
            key = f"enchantment.{MOD}.{identifier}"
            if data["description"].get("translate") != key or not lang.get(key):
                raise ValueError(f"{locale}: {key}")
    check_descriptions(definitions)
    print("91 enchantment definitions, effect files, Java keys and names OK", flush=True)


def check_descriptions(definitions):
    """Validate machine-readable promises from both documents, excluding design placeholders."""
    def entries(filename):
        sections = re.split(r"^### ", (ROOT / filename).read_text(encoding="utf-8-sig"), flags=re.M)[1:]
        return [section for section in sections if "**可附魔**" in section or "**效果**" in section]

    tags = RES / "data/minecraft/tags/enchantment"
    groups = {name: set(read(tags / (name + ".json"))["values"])
              for name in ("treasure", "non_treasure", "curse")}
    carriers = {
        "护腿": "leg_armor", "头盔": "head_armor", "胸甲": "chest_armor",
        "靴子": "foot_armor", "鞋子": "foot_armor", "盾牌": "shield", "三叉戟": "trident",
        "龙蛋": "dragon_egg", "下界之星": "nether_star", "锄头": "hoes", "重锤": "mace",
        "武器": "all_weapon", "近战武器": "melee_weapon", "远程武器": "ranged_weapon",
        "盔甲和盾牌": "armor_and_shield", "胸甲和盾牌": "armor_chest_and_shield",
        "山羊角": "goat_horn", "弩": "crossbow", "不死图腾": "totem", "挖掘工具": "mining",
    }
    seen = set()
    for readme, design in zip(entries("README.md"), entries("ENCHANTMENTS.md"), strict=True):
        name = design.split("`")[1]
        data = definitions[name]
        if name in seen:
            raise ValueError(f"Duplicate design entry {name}")
        seen.add(name)
        carrier = re.search(r"可附魔\*\*:(.+)", design)[1].strip()
        if name in {"hang", "gold_wine_cup"} and data["supported_items"] != {"type": "neoforge:any"}:
            raise ValueError(f"{name}: must support all items")
        expected = carriers.get(carrier)
        if expected and data["supported_items"].split("/")[-1].split(":")[-1] != expected:
            raise ValueError(f"{name}: expected {carrier}, got {data['supported_items']}")
        for section in (readme, design):
            rarity = re.search(r"稀有度\*\*[:：](.+)", section)
            if not rarity:
                continue
            text = rarity[1]
            for label, tag in (("普通附魔", "non_treasure"), ("宝藏附魔", "treasure"), ("诅咒附魔", "curse")):
                if text.startswith(label) and f"{MOD}:{name}" not in groups[tag]:
                    raise ValueError(f"{name}: {label} missing from {tag}")
            for label, level in (("两级", 2), ("三级", 3)):
                if label in text and data["max_level"] != level:
                    raise ValueError(f"{name}: expected {level} levels")
    if seen != set(definitions) or groups["treasure"] & groups["non_treasure"]:
        raise ValueError("Document coverage or rarity conflict")
    print(f"Both documents cover {len(seen)} definitions; declared rarity, levels and known carriers OK")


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
