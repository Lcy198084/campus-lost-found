# -*- coding: utf-8 -*-
"""根据中期报告 Markdown 生成 docx 文档。

支持的标记：
  ## / ###           一级、二级标题
  <<FIG 路径|标题|宽度cm>>   居中图片 + 图题
  <<TCAP 标题>>             居中表格标题
  | 表格行 |                 Markdown 表格（自动跳过分隔行）
  其他非空行            正文段落（首行缩进两字）
"""
from pathlib import Path

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml.ns import qn
from docx.shared import Cm, Pt

BASE = Path(__file__).resolve().parent
MD = BASE / "中期报告_基于大模型语义匹配的校园AI失物招领系统.md"
OUT = BASE / "中期报告_基于大模型语义匹配的校园AI失物招领系统.docx"

doc = Document()
sec = doc.sections[0]
sec.page_width = Cm(21.0)
sec.page_height = Cm(29.7)
sec.top_margin = Cm(2.5)
sec.bottom_margin = Cm(2.5)
sec.left_margin = Cm(3.0)
sec.right_margin = Cm(2.5)

normal = doc.styles["Normal"]
normal.font.name = "Times New Roman"
normal.font.size = Pt(12)
normal._element.rPr.rFonts.set(qn("w:eastAsia"), "宋体")


def set_run(run, east="宋体", size=12, bold=False):
    run.font.name = "Times New Roman"
    run.font.size = Pt(size)
    run.font.bold = bold
    rpr = run._element.get_or_add_rPr()
    rfonts = rpr.get_or_add_rFonts()
    rfonts.set(qn("w:eastAsia"), east)


def h1(text):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(10)
    p.paragraph_format.space_after = Pt(4)
    p.paragraph_format.line_spacing = 1.25
    set_run(p.add_run(text), east="黑体", size=15)
    return p


def h2(text):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(6)
    p.paragraph_format.space_after = Pt(2)
    p.paragraph_format.line_spacing = 1.25
    set_run(p.add_run(text), east="黑体", size=14)
    return p


def body(text):
    p = doc.add_paragraph()
    p.paragraph_format.line_spacing = 1.25
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.first_line_indent = Pt(24)
    set_run(p.add_run(text), east="宋体", size=12)
    return p


def figure(rel_path, caption, width_cm):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(5)
    p.paragraph_format.space_after = Pt(0)
    p.add_run().add_picture(str(BASE / rel_path), width=Cm(width_cm))
    c = doc.add_paragraph()
    c.alignment = WD_ALIGN_PARAGRAPH.CENTER
    c.paragraph_format.space_before = Pt(2)
    c.paragraph_format.space_after = Pt(8)
    set_run(c.add_run(caption), east="宋体", size=10.5)


def table_caption(text):
    c = doc.add_paragraph()
    c.alignment = WD_ALIGN_PARAGRAPH.CENTER
    c.paragraph_format.space_before = Pt(5)
    c.paragraph_format.space_after = Pt(2)
    set_run(c.add_run(text), east="宋体", size=10.5, bold=True)


def add_table(rows):
    header, *data = rows
    table = doc.add_table(rows=len(rows), cols=len(header))
    table.style = "Table Grid"
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    for r_idx, row in enumerate([header] + data):
        for c_idx in range(len(header)):
            text = row[c_idx] if c_idx < len(row) else ""
            cell = table.cell(r_idx, c_idx)
            cell.text = ""
            p = cell.paragraphs[0]
            p.paragraph_format.space_before = Pt(1)
            p.paragraph_format.space_after = Pt(1)
            p.paragraph_format.line_spacing = 1.1
            if r_idx == 0 or c_idx == 0:
                p.alignment = WD_ALIGN_PARAGRAPH.CENTER if r_idx == 0 else WD_ALIGN_PARAGRAPH.LEFT
            set_run(p.add_run(text), east="宋体", size=10.5, bold=(r_idx == 0))
    tail = doc.add_paragraph()
    tail.paragraph_format.space_before = Pt(0)
    tail.paragraph_format.space_after = Pt(2)
    tail.paragraph_format.line_spacing = 1.0
    set_run(tail.add_run(""), size=4)


def parse_md():
    lines = MD.read_text(encoding="utf-8").splitlines()
    # 封面
    title = lines[0].lstrip("# ").strip()
    meta_lines = []
    idx = 1
    while idx < len(lines) and not lines[idx].startswith("## "):
        line = lines[idx].strip()
        if line and line != "---":
            meta_lines.append(line)
        idx += 1

    t = doc.add_paragraph()
    t.alignment = WD_ALIGN_PARAGRAPH.CENTER
    t.paragraph_format.space_before = Pt(60)
    t.paragraph_format.space_after = Pt(60)
    set_run(t.add_run(title), east="黑体", size=22)
    for line in meta_lines:
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.line_spacing = 2.0
        set_run(p.add_run(line), east="宋体", size=14)
    b = doc.add_paragraph()
    b.alignment = WD_ALIGN_PARAGRAPH.CENTER
    b.paragraph_format.space_before = Pt(70)
    set_run(b.add_run("哈尔滨工业大学教务处制"), east="宋体", size=14)
    doc.add_page_break()

    i = idx
    while i < len(lines):
        line = lines[i].strip()
        if not line:
            i += 1
            continue
        if line.startswith("### "):
            h2(line[4:].strip())
            i += 1
        elif line.startswith("## "):
            h1(line[3:].strip())
            i += 1
        elif line.startswith("<<FIG "):
            inner = line[len("<<FIG ") : line.rindex(">>")].strip()
            path, caption, width = [p.strip() for p in inner.split("|")]
            figure(path, caption, float(width))
            i += 1
        elif line.startswith("<<TCAP "):
            table_caption(line[len("<<TCAP ") : line.rindex(">>")].strip())
            i += 1
        elif line.startswith("|"):
            rows = []
            while i < len(lines) and lines[i].strip().startswith("|"):
                row_line = lines[i].strip()
                i += 1
                cells = [c.strip() for c in row_line.strip("|").split("|")]
                if all(set(c) <= set("-: ") for c in cells):
                    continue
                rows.append(cells)
            add_table(rows)
        else:
            body(line)
            i += 1


if __name__ == "__main__":
    parse_md()
    doc.save(OUT)
    size_kb = OUT.stat().st_size / 1024
    print(f"saved {OUT} ({size_kb:.1f} KB)")
