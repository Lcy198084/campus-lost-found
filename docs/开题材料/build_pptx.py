# -*- coding: utf-8 -*-
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.oxml.ns import qn

DESK = r"C:\Users\Administrator\Desktop"
OUT = DESK + r"\开题答辩PPT_校园AI失物招领系统.pptx"

NAVY = RGBColor(0x1F, 0x4E, 0x79)
DARK = RGBColor(0x33, 0x33, 0x33)
GRAY = RGBColor(0x59, 0x59, 0x59)

prs = Presentation()
prs.slide_width = Inches(13.333)
prs.slide_height = Inches(7.5)
BLANK = prs.slide_layouts[6]


def set_run(run, size=18, bold=False, color=DARK, name="微软雅黑"):
    run.font.size = Pt(size)
    run.font.bold = bold
    run.font.color.rgb = color
    run.font.name = name
    rPr = run._r.get_or_add_rPr()
    ea = rPr.find(qn("a:ea"))
    if ea is None:
        ea = rPr.makeelement(qn("a:ea"), {})
        rPr.append(ea)
    ea.set("typeface", name)


def add_textbox(slide, left, top, width, height):
    tb = slide.shapes.add_textbox(left, top, width, height)
    tf = tb.text_frame
    tf.word_wrap = True
    return tb, tf


def title_bar(slide, title):
    tb, tf = add_textbox(slide, Inches(0.6), Inches(0.4), Inches(12.1), Inches(0.9))
    tf.text = title
    set_run(tf.paragraphs[0].runs[0], 30, True, NAVY)
    # accent line
    from pptx.enum.shapes import MSO_SHAPE
    ln = slide.shapes.add_shape(MSO_SHAPE.RECTANGLE, Inches(0.65), Inches(1.28), Inches(2.4), Inches(0.06))
    ln.fill.solid()
    ln.fill.fore_color.rgb = NAVY
    ln.line.fill.background()


def bullets(tf, items):
    first = True
    for text, level, bold in items:
        p = tf.paragraphs[0] if first else tf.add_paragraph()
        first = False
        p.space_after = Pt(10)
        prefix = "• " if level == 0 else "　　– "
        p.text = prefix + text
        sz = 20 if level == 0 else 17
        set_run(p.runs[0], sz, bold, DARK if level == 0 else GRAY)


def cover():
    s = prs.slides.add_slide(BLANK)
    tb, tf = add_textbox(s, Inches(1.0), Inches(2.0), Inches(11.3), Inches(1.6))
    tf.text = "基于大模型语义匹配的校园AI失物招领系统设计与实现"
    set_run(tf.paragraphs[0].runs[0], 34, True, NAVY)
    tb2, tf2 = add_textbox(s, Inches(1.0), Inches(3.6), Inches(11.3), Inches(0.7))
    tf2.text = "毕业设计开题答辩"
    set_run(tf2.paragraphs[0].runs[0], 22, False, GRAY)
    info = ["专　业：软件工程", "学　生：【姓名】", "学　号：【学号】", "指导教师：【指导教师】", "日　期：2026年10月30日"]
    tb3, tf3 = add_textbox(s, Inches(3.5), Inches(4.6), Inches(6.3), Inches(2.2))
    first = True
    for line in info:
        p = tf3.paragraphs[0] if first else tf3.add_paragraph()
        first = False
        p.alignment = PP_ALIGN.CENTER
        p.space_after = Pt(6)
        p.text = line
        set_run(p.runs[0], 18, False, DARK)


def content(title, items, img=None, img_w=None, img_left=None, img_top=None):
    s = prs.slides.add_slide(BLANK)
    title_bar(s, title)
    if img:
        tb, tf = add_textbox(s, Inches(0.6), Inches(1.55), Inches(6.7), Inches(5.6))
        bullets(tf, items)
        s.shapes.add_picture(DESK + "\\" + img, img_left, img_top, width=img_w)
    else:
        tb, tf = add_textbox(s, Inches(0.6), Inches(1.55), Inches(12.0), Inches(5.6))
        bullets(tf, items)
    return s


# 1 封面
cover()

# 2 选题背景
content("选题背景", [
    ("校园失物高频：校园卡、钥匙、水杯、耳机等", 0, False),
    ("现状：失物招领处、微信群、表白墙，信息分散、靠人工翻找", 0, False),
    ("核心痛点：同一物品，双方描述不一样", 0, True),
    ("寻物人写：蓝色的不锈钢保温杯，二食堂丢的", 1, False),
    ("登记写的是：蓝色金属水杯", 1, False),
    ("关键词检索，保温杯对不上水杯，物品找不回", 1, False),
])

# 3 我的方案
content("我的方案", [
    ("传统做法：关键词或固定分类匹配，词面一致才能中", 0, False),
    ("我的做法：大模型语义匹配，意思一致就能中", 0, True),
    ("用大模型把文字变成语义向量，再比较向量之间的远近", 0, False),
    ("保温杯和水杯字不一样，但意思一样，系统能自动配对", 0, False),
])

# 4 研究目的与意义
content("研究目的与意义", [
    ("目的：设计实现校园AI失物招领系统，核心是语义匹配引擎", 0, True),
    ("理论意义：语义匹配在垂直场景的工程化落地，可复用", 0, False),
    ("现实意义：提高失物找回率，减少浪费，可推广到社区企业", 0, False),
])

# 5 国内外研究现状
content("国内外研究现状", [
    ("大模型与语义向量：BERT 到大模型，语义表示已成熟，bge、Qwen 开源可用", 0, False),
    ("语义匹配与向量检索：表示型召回加交互型精排加 FAISS，两阶段范式成熟", 0, False),
    ("失物招领系统：现有多为关键词或分类检索，缺少语义匹配能力", 0, False),
    ("把语义匹配作为核心能力来做的系统还缺乏，是本课题切入点", 0, True),
])

# 6 主要研究内容 + 图3-1
content("主要研究内容", [
    ("核心：语义匹配引擎，多路召回加大模型精排", 0, True),
    ("支撑：用户管理、失物登记、寻物检索、认领管理、消息通知、数据统计、后台管理", 0, False),
    ("外加：数据集构建和对比实验", 0, False),
    ("工作分三块：算法、系统、实验", 0, True),
], img="图3-1_系统功能模块图.png", img_w=Inches(10.6), img_left=Inches(1.3), img_top=Inches(4.15))

# 7 语义匹配引擎 + 图4-1
content("语义匹配引擎两阶段方案", [
    ("阶段一 多路召回", 0, True),
    ("关键词属性精确召回，加上语义向量召回，两条路并行", 1, False),
    ("先求全，保证该找到的都能找到", 1, False),
    ("阶段二 大模型精排", 0, True),
    ("逐条判断是不是同一件东西并打分", 1, False),
    ("先求准，保证排在前面的确实正确", 1, False),
], img="图4-1_语义匹配引擎两阶段流程图.png", img_w=Inches(4.6), img_left=Inches(8.2), img_top=Inches(1.75))

# 8 技术路线与架构 + 图4-2
content("技术路线与架构", [
    ("前端：Vue", 0, False),
    ("业务后端：SpringBoot，Java", 0, False),
    ("AI 后端：Flask，Python，含 bge、FAISS、Qwen", 0, False),
    ("存储：MySQL 加 Redis", 0, False),
    ("前后端分离，双后端通过 RESTful API 通信", 0, True),
], img="图4-2_系统总体架构图.png", img_w=Inches(5.2), img_left=Inches(7.7), img_top=Inches(1.9))

# 9 可行性分析
content("可行性分析", [
    ("技术可行：bge 与 Qwen 开源、FAISS 成熟，语义向量 CPU 即可跑，可离线演示", 0, True),
    ("数据可行：失物招领语料可自建，规模可控", 0, False),
    ("时间可行：一学期分四阶段，节奏清晰", 0, False),
    ("风险可控：本地算力不足时，精排降级为 API 调用", 0, False),
])

# 10 工作量与进度安排
content("工作量与进度安排", [
    ("2026年11月：准备与预研，文献与环境搭建", 0, False),
    ("2026年12月至2027年3月：核心功能开发，中期答辩前出原型", 0, False),
    ("2027年3月至4月：系统完善与对比实验", 0, False),
    ("2027年5月：论文撰写与结题答辩", 0, False),
    ("整体节奏符合学院进度要求", 0, True),
])

# 11 预期成果与创新点
content("预期成果与创新点", [
    ("成果：可运行系统、语义匹配数据集、对比实验报告、毕业论文", 0, True),
    ("创新点一：把大模型语义匹配引入失物招领，解决语义差异", 0, False),
    ("创新点二：多路召回加大模型精排的工程化落地", 0, False),
    ("创新点三：系统化对比实验，量化验证效果", 0, False),
])

# 12 可能的问题与应对
content("可能的问题与应对", [
    ("数据集构建成本：模拟构造、模板扩充、少量人工标注", 0, False),
    ("大模型算力受限：小模型或量化、API 降级", 0, False),
    ("异构系统集成：统一 API 规范、分模块测试、Redis 异步解耦", 0, False),
    ("整体风险可控", 0, True),
])

# 13 结束页
s = prs.slides.add_slide(BLANK)
tb, tf = add_textbox(s, Inches(1.0), Inches(3.0), Inches(11.3), Inches(1.2))
tf.text = "谢谢各位老师，请批评指正"
tf.paragraphs[0].alignment = PP_ALIGN.CENTER
set_run(tf.paragraphs[0].runs[0], 36, True, NAVY)

prs.save(OUT)
print("SAVED:", OUT)
