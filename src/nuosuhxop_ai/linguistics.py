import unicodedata
from .config import UNICODE_START, UNICODE_END

def is_nuosu_syllable_char(ch: str) -> bool:
    cp = ord(ch)
    return UNICODE_START <= cp <= UNICODE_END and unicodedata.category(ch) != "Cn"

def validate_nuosu_text(text: str):
    yi = [c for c in text if UNICODE_START <= ord(c) <= UNICODE_END]
    invalid = [c for c in yi if not is_nuosu_syllable_char(c)]
    return {
        "yi_count": len(yi),
        "invalid": invalid,
        "valid": not invalid,
        "note": "Unicode 范围检查只验证字符编码，不验证词义、语法或语言地道程度。"
    }
