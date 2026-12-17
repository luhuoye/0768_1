import xml.etree.ElementTree as ET
from pathlib import Path

def read_strings_xml(path):
    tree = ET.parse(path)
    root = tree.getroot()
    result = []
    for node in root:
        if node.tag in ("string", "string-array", "plurals"):
            name = node.attrib.get("name", "")
            if node.tag == "string":
                result.append({"name": name, "text": node.text or "", "tag": node.tag})
    return result

def write_strings_xml(items, output_path):
    root = ET.Element("resources")
    for item in items:
        node = ET.SubElement(root, "string", {"name": item["name"]})
        node.text = item.get("translation", item.get("text", ""))
    tree = ET.ElementTree(root)
    ET.indent(tree, space="    ")
    Path(output_path).parent.mkdir(parents=True, exist_ok=True)
    tree.write(output_path, encoding="utf-8", xml_declaration=True)
