import re
import subprocess
import sys
import xml.etree.ElementTree as ET


def main() -> int:
    path, needle = sys.argv[1], sys.argv[2]
    tree = ET.parse(path)
    for node in tree.iter("node"):
        text = (node.get("text") or "") + " " + (node.get("content-desc") or "")
        if needle and needle in text:
            numbers = [int(n) for n in re.findall(r"-?\d+", node.get("bounds") or "")]
            if len(numbers) >= 4:
                x = (numbers[0] + numbers[2]) // 2
                y = (numbers[1] + numbers[3]) // 2
                print("tap", needle, x, y)
                subprocess.run(["adb", "shell", "input", "tap", str(x), str(y)], check=True)
                return 0
    print("not found:", needle)
    return 1


if __name__ == "__main__":
    raise SystemExit(main())
