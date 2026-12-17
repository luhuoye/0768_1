"""Controlled translation engine: term lookup + rule-based candidate generation."""

from __future__ import annotations

from dataclasses import dataclass, field
from typing import Optional

from .kb import KnowledgeBase, Term, placeholders_intact


@dataclass
class TranslationCandidate:
    text: str
    strategy: str
    grammar_note: str
    risks: str
    status: str = "候选"


@dataclass
class TranslationResult:
    source: str
    resource_path: str
    context: str
    approved_hits: list[Term] = field(default_factory=list)
    recommended: Optional[TranslationCandidate] = None
    alternatives: list[TranslationCandidate] = field(default_factory=list)
    placeholder_ok: bool = True
    placeholder_msg: str = ""
    length_risk: str = "未知"
    conflicts: str = "无"
    human_questions: list[str] = field(default_factory=list)
    notes: str = ""

    def format_report(self) -> str:
        lines = [
            "====================",
            f"源文：{self.source}",
            f"资源路径：{self.resource_path}",
            f"语境：{self.context}",
            "目标语言：凉山规范彝文（iii）",
            f"已批准术语命中：{len(self.approved_hits)} 条",
        ]
        for h in self.approved_hits:
            lines.append(
                f"  - [{h.term_id}] {h.source_term} → {h.target_term or '（空）'} "
                f"({h.status}) ctx={h.context}"
            )
        if self.recommended:
            r = self.recommended
            lines.append(
                f"推荐译文：{r.text or '（待母语者提供）'} / 策略：{r.strategy} / "
                f"语法：{r.grammar_note} / 占位符：{self.placeholder_msg} / "
                f"长度风险：{self.length_risk} / 状态：{r.status}"
            )
        else:
            lines.append("推荐译文：无（信息不足或仅命中空候选）")
        if self.alternatives:
            lines.append("备选方案：")
            for i, a in enumerate(self.alternatives, 1):
                lines.append(f"  {i}. {a.text or '（空）'} | {a.strategy} | {a.status} | {a.risks}")
        lines.append(f"冲突检查：{self.conflicts}")
        if self.human_questions:
            lines.append("需要人工确认的问题：")
            for q in self.human_questions:
                lines.append(f"  - {q}")
        else:
            lines.append("需要人工确认的问题：无（仍建议母语者终审）")
        lines.append("====================")
        return "\n".join(lines)


class ControlledTranslator:
    """Rule + terminology driven translator. Does NOT auto-approve."""

    UNTRANSLATABLE = {
        "Wi-Fi", "GPS", "5G", "4G", "USB", "NFC", "APK", "OTA", "VPN",
        "HTML", "HTTP", "HTTPS", "JSON", "XML", "SDK", "API",
        "Android", "Google", "Pixel", "Chrome", "YouTube",
    }

    def __init__(self, kb: KnowledgeBase):
        self.kb = kb

    def translate(
        self,
        source: str,
        context: str = "",
        resource_path: str = "",
    ) -> TranslationResult:
        source = source.strip()
        result = TranslationResult(
            source=source,
            resource_path=resource_path or "(未指定)",
            context=context or "(未指定)",
        )

        # Exact untranslatable
        if source in self.UNTRANSLATABLE:
            cand = TranslationCandidate(
                text=source,
                strategy="保留缩写/品牌",
                grammar_note="铁律：不翻译技术缩写与品牌",
                risks="无",
                status="候选",  # still candidate until human confirms usage context
            )
            result.recommended = cand
            result.human_questions.append("确认该字符串在此语境下确实应保留原文")
            ok, msg = placeholders_intact(source, source)
            result.placeholder_ok, result.placeholder_msg = ok, msg
            return result

        # Lookup
        approved = self.kb.lookup(source, context, approved_only=True)
        all_hits = self.kb.lookup(source, context, approved_only=False)
        result.approved_hits = approved

        if approved and approved[0].target_term:
            # Use approved — still report, do not invent
            t = approved[0]
            cand = TranslationCandidate(
                text=t.target_term,
                strategy=t.strategy or "已批准术语",
                grammar_note=f"来自术语库 {t.term_id}；context={t.context}",
                risks="请确认 context 完全匹配",
                status="已批准",
            )
            result.recommended = cand
            result.length_risk = self._length_risk(source, t.target_term)
            ok, msg = placeholders_intact(source, t.target_term)
            result.placeholder_ok, result.placeholder_msg = ok, msg
            if len(approved) > 1:
                result.conflicts = f"同 source+context 有多条已批准，请人工裁决"
                result.human_questions.append("存在多条已批准译法，需统一")
            return result

        # No approved target: generate structured candidates (placeholders only)
        # We do NOT invent Yi script without native input.
        candidates: list[TranslationCandidate] = []

        # Candidate 1: keep original + pending review
        candidates.append(
            TranslationCandidate(
                text="",  # intentionally empty — force human/native input
                strategy="待审核（保留原文）",
                grammar_note="无已批准译法；不凭空造词。请母语者按借音/意译优先级提供",
                risks="强行 AI 造词违反任务书",
                status="待审核",
            )
        )

        # Candidate 2: if similar terms exist, suggest pattern
        similar = self.kb.search(source, limit=5)
        if similar:
            note = "；".join(
                f"{s.source_term}({s.status})={s.target_term or '空'}" for s in similar[:3]
            )
            candidates.append(
                TranslationCandidate(
                    text="",
                    strategy="参考相似术语后人工构造",
                    grammar_note=f"相似条目：{note}",
                    risks="相似不等于同义，需 context 区分",
                    status="候选",
                )
            )

        # Candidate 3: loanword path reminder
        candidates.append(
            TranslationCandidate(
                text="",
                strategy="借音（普通话→规范音节）优先",
                grammar_note="规范方案：新词原则上从普通话借入；用 819 音节书写",
                risks="读音对应需母语者确认",
                status="候选",
            )
        )

        result.recommended = candidates[0]
        result.alternatives = candidates[1:]
        result.human_questions.extend(
            [
                "请母语者提供规范彝文译法（借音或意译）",
                "确认 context 是否唯一（避免多义冲突）",
                "若为 UI 短标签，评估长度风险",
            ]
        )
        ok, msg = placeholders_intact(source, source)
        result.placeholder_ok, result.placeholder_msg = ok, msg
        result.length_risk = "待译文产生后评估"
        result.notes = (
            "引擎拒绝自动生成彝文字形，避免违反「不把 AI 生成词当规范」原则。"
            "请在术语库中补充经审核的 target_term 后再使用。"
        )
        return result

    @staticmethod
    def _length_risk(source: str, target: str) -> str:
        if not target:
            return "无译文"
        ratio = len(target) / max(len(source), 1)
        if ratio > 1.8:
            return "高（明显更长，注意按钮/状态栏）"
        if ratio > 1.3:
            return "中"
        return "低"


# --- AI augmentation (optional) ---
def translate_with_optional_ai(self, source: str, context: str = "", resource_path: str = "", use_ai: bool = False):
    """Base controlled translate; optionally append Ollama candidate block."""
    result = self.translate(source, context, resource_path)
    if not use_ai:
        return result
    try:
        from .ai_backend import generate_candidate, ollama_available
    except ImportError:
        result.notes = (result.notes or "") + "\nAI 模块未找到。"
        return result
    if not ollama_available():
        result.human_questions.append("本地 Ollama 未运行；已跳过 AI 候选（可安装 ollama 并 pull 小模型）")
        return result
    ai = generate_candidate(source, context)
    if ai.ok and ai.text:
        result.notes = (result.notes or "") + f"\n\n--- AI候选（模型={ai.model}，强制候选）---\n{ai.text}"
        result.human_questions.append("AI 输出必须经母语者审核后方可采纳")
    else:
        result.human_questions.append(f"AI 调用失败: {ai.error}")
    return result

ControlledTranslator.translate_with_optional_ai = translate_with_optional_ai

# === OPTIONAL AI HOOK ===
def attach_ai_candidate(translator, result, source, context, use_ai=False):
    """Mutate TranslationResult with optional Ollama output."""
    if not use_ai:
        return result
    try:
        from .ai_backend import generate_candidate, ollama_available
    except ImportError:
        result.notes = (result.notes or "") + "\nAI 模块未找到。"
        return result
    if not ollama_available():
        result.human_questions.append("本地 Ollama 未运行；已跳过 AI 候选")
        return result
    ai = generate_candidate(source, context)
    if ai.ok and ai.text:
        result.notes = (result.notes or "") + f"\n\n--- AI候选（模型={ai.model}，强制状态=候选）---\n{ai.text}"
        result.human_questions.append("AI 输出必须经母语者审核后方可采纳")
    else:
        result.human_questions.append(f"AI 调用失败: {ai.error}")
    return result
