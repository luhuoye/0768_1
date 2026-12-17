from nuosuhxop_ai.database import Database

def test_add_and_search_term(tmp_path):
    db = Database(tmp_path / "test.sqlite")
    db.add_term({
        "chinese": "测试术语", "nuosu": "ꆈꌠ",
        "root_analysis": "测试依据", "status": "active"
    })
    rows = db.search_terms("测试术语")
    assert len(rows) == 1
    assert rows[0]["nuosu"] == "ꆈꌠ"
