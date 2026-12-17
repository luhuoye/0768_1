from nuosuhxop_ai.linguistics import validate_nuosu_text

def test_nuosu_unicode_range():
    result = validate_nuosu_text("ꆈꌠꉙ")
    assert result["yi_count"] == 3
    assert result["valid"]
