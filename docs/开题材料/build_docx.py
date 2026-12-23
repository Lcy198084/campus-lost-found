# -*- coding: utf-8 -*-
from docx import Document
from docx.shared import Pt, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml.ns import qn

DESK = r"C:\Users\Administrator\Desktop"
OUT = DESK + r"\开题报告_基于大模型语义匹配的校园AI失物招领系统.docx"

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
    p.paragraph_format.space_before = Pt(6)
    p.paragraph_format.space_after = Pt(3)
    p.paragraph_format.line_spacing = 1.25
    set_run(p.add_run(text), east="黑体", size=15, bold=False)
    return p


def h2(text):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(3)
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing = 1.25
    set_run(p.add_run(text), east="黑体", size=14, bold=False)
    return p


def body(text, indent=True):
    p = doc.add_paragraph()
    p.paragraph_format.line_spacing = 1.25
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(0)
    if indent:
        p.paragraph_format.first_line_indent = Pt(24)
    set_run(p.add_run(text), east="宋体", size=12)
    return p


def figure(path, caption, width_cm):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(4)
    p.paragraph_format.space_after = Pt(0)
    p.add_run().add_picture(DESK + "\\" + path, width=Cm(width_cm))
    c = doc.add_paragraph()
    c.alignment = WD_ALIGN_PARAGRAPH.CENTER
    c.paragraph_format.space_before = Pt(2)
    c.paragraph_format.space_after = Pt(8)
    set_run(c.add_run(caption), east="宋体", size=10.5)


def ref(text):
    p = doc.add_paragraph()
    p.paragraph_format.line_spacing = 1.25
    p.paragraph_format.space_after = Pt(0)
    set_run(p.add_run(text), east="宋体", size=10.5)
    return p


# ============ 封面 ============
t = doc.add_paragraph()
t.alignment = WD_ALIGN_PARAGRAPH.CENTER
t.paragraph_format.space_before = Pt(60)
t.paragraph_format.space_after = Pt(60)
set_run(t.add_run("本科毕业论文（设计）开题报告"), east="黑体", size=22)

cover_lines = [
    "题　　目：基于大模型语义匹配的校园AI失物招领系统设计与实现",
    "专　　业：软件工程",
    "学　　生：【姓名】",
    "学　　号：【学号】",
    "指导教师：【指导教师】",
    "日　　期：2026年10月30日",
]
for line in cover_lines:
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.line_spacing = 2.0
    set_run(p.add_run(line), east="宋体", size=14)

b = doc.add_paragraph()
b.alignment = WD_ALIGN_PARAGRAPH.CENTER
b.paragraph_format.space_before = Pt(80)
set_run(b.add_run("哈尔滨工业大学教务处制"), east="宋体", size=14)

doc.add_page_break()

# ============ 正文 ============
h1("1．课题来源及研究的目的和意义")
h2("1.1 课题背景")
body("校园是失物发生的高频场所。校园卡、钥匙、雨伞、水杯、耳机、课本等物品在学生的日常学习生活中频繁遗失，失物招领的需求量大且持续存在。目前高校的失物招领主要依靠三种渠道，一是线下的失物招领处与公告栏，二是微信群、QQ 群和校园表白墙等社交平台，三是学校或学生组织搭建的简单失物招领网站或公众号。这三种方式在信息的归集、检索和匹配环节都存在明显不足，信息分散、时效性差、缺少统一入口，其中最突出的问题在于，检索普遍依赖关键词或固定分类的精确匹配，无法处理自然语言描述之间的语义差异。")
body("语义差异是失物招领场景中影响匹配效果的主要因素。失主登记失物和寻物人描述同一物品时，用词往往并不一致。例如，寻物人发布的信息是丢失了一个蓝色的不锈钢保温杯，今天上午在二食堂附近，而拾到者登记的信息可能是蓝色金属水杯，二食堂。传统系统基于关键词进行检索时，保温杯和水杯无法命中，基于固定分类检索则需要双方都选择正确的水杯类别，这两种方式都难以将两条信息关联起来，导致大量本可找回的失物因为表述不一致而未能找回。失物招领的本质，是把用不同语言描述同一物品的两条信息正确地配对起来，这恰恰是关键词匹配无法胜任、而语义匹配擅长的任务。")
body("与此同时，以大规模预训练语言模型和语义向量表示为代表的自然语言处理技术在近年来取得了重要进展。大模型具备较强的语义理解能力，能够跨越表层词汇的差异、捕捉深层的语义关联。基于语义向量的向量检索技术则能够在大量文本中高效地找到语义相近的内容。这两项技术的结合，为文本语义匹配提供了成熟的解决方案，也为解决失物招领中的语义差异问题提供了可行的技术路径。")
body("基于上述背景，本课题拟设计并实现一个基于大模型语义匹配的校园 AI 失物招领系统，利用大模型的语义理解能力替代传统的关键词匹配，提升失物招领场景下的匹配准确率与召回效率。该课题既有明确的现实需求，也具备成熟可行的技术基础。")

h2("1.2 研究目的和意义")
body("本研究旨在设计并实现一个面向校园场景的 AI 失物招领系统，其核心是构建一个大模型语义匹配引擎，实现失物登记信息与寻物描述之间的智能语义配对。具体研究目标如下。")
body("第一，构建校园失物招领语义匹配数据集。采集、整理并清洗校园场景下的失物与寻物描述语料，形成可用于评测与调优的数据集，为语义匹配引擎的验证提供数据基础。")
body("第二，设计并实现语义匹配引擎。融合多路召回与大模型精排，多路召回包括基于关键词和属性的精确召回、基于语义向量的语义召回，大模型精排则对召回结果进行匹配打分，在保证召回率的同时提升匹配准确率。")
body("第三，设计并实现完整的失物招领业务系统。覆盖用户管理、失物登记、寻物检索、认领管理、消息通知等完整业务流程的前后端系统，使语义匹配引擎在真实业务流程中落地。")
body("第四，开展对比实验。将传统关键词匹配、向量语义匹配、大模型精排三种方案进行系统对比，量化验证语义匹配带来的准确率提升。")
body("本研究的理论意义在于，将大模型语义匹配技术落地于失物招领这一垂直领域场景，探索表示型语义检索与大模型精排相结合的工程化方案，为语义匹配技术在信息管理类场景中的应用提供可复用的实践参考。")
body("本研究的现实意义在于，有效缓解校园失物招领中的语义差异问题，提升失物找回的成功率与效率，减少物品浪费。同时系统具备较好的可迁移性，可以推广到社区、企业、公共交通等更多物品寻回场景，具有一定的社会与实用价值。")

h1("2．国内外在该方向的研究现状及分析")
h2("2.1 大语言模型与语义表示技术研究现状")
body("自然语言处理技术经历了从传统统计方法到预训练语言模型、再到大规模语言模型的演进过程。Transformer 架构奠定了自注意力机制的基础，使模型能够高效地建模长距离依赖[1]。BERT 通过掩码语言建模与下一句预测的双向预训练，显著提升了各类自然语言理解任务的表现[2]。此后，以 GPT 系列为代表的生成式预训练语言模型不断扩展参数规模，展现出较强的少样本和零样本学习能力[3]，并逐步演化为当前的大语言模型。")
body("在语义表示方面，预训练语言模型输出的句子级向量是语义匹配的基础。Sentence-BERT 通过孪生网络与对比学习，训练出可直接用于语义相似度计算的句子向量，使向量化表示能够高效地支撑检索与匹配任务[4]。近年来，面向中文的通用语义向量模型通过大规模对比预训练与指令微调，在中文语义检索与匹配任务上取得了较好的效果，为本课题提供了可直接使用的语义向量基础[5]，BGE M3 等模型进一步实现了多语言、多功能与多粒度的统一向量表示[6]。与此同时，以 Qwen 为代表的国产开源大模型提供了开放权重和较强的中文理解能力，使大模型语义理解与向量检索相结合的工程化方案可以在本地实现[7]，其 Qwen2.5 版本进一步提升了推理能力[8]。")
body("总体来看，大语言模型与语义表示技术已经较为成熟，为下游垂直场景的语义理解提供了较强的基础能力，是解决失物招领语义差异问题的关键技术支撑。")

h2("2.2 语义匹配与向量检索技术研究现状")
body("文本语义匹配的方法大致可以分为两类，一类是表示型方法，一类是交互型方法。表示型方法分别将两条文本编码为向量后计算相似度，检索效率高、适合大规模候选召回，但匹配精度相对有限[4]。交互型方法将两条文本拼接后送入模型进行深度交互，匹配精度高，但计算开销较大、不适合对大量候选逐一计算，通常用作精排阶段[9]。BM25 等基于词频的经典检索算法仍是关键词检索的基线方法[10]。")
body("在向量检索方面，为了在大量候选文本中快速找到语义最相近的向量，近似最近邻检索被广泛采用。FAISS 是 Meta 开源的高效向量相似度检索库，支持在亿级向量上以 GPU 或 CPU 进行快速近邻搜索，是当前常用的向量检索基础设施之一[11]，Milvus 等向量数据库则提供了面向大规模向量数据的管理能力[12]。稠密检索通过双塔模型将查询与文档映射到同一向量空间进行相似度匹配，已经在开放域问答等任务中验证了有效性[13]。")
body("在检索增强与重排方面，检索增强生成范式展示了检索与生成结合的有效性，为知识密集型任务提供了框架借鉴[14]。HyDE 等方案通过大模型对查询进行改写与假设文档生成，进一步缩小了查询与文档之间的语义差距[15]。基于交叉编码器的重排方法则被证明能够显著提升检索结果中排序的准确率[9]。")
body("综合来看，表示型召回加交互型精排的两阶段语义匹配范式已经成熟，这正是本课题构建失物招领语义匹配引擎所采用的核心技术思路。")

h2("2.3 校园失物招领系统研究现状")
body("失物招领系统是信息管理类系统的典型应用场景。现有校园失物招领系统多采用传统 Web 开发模式，功能上覆盖失物信息发布、浏览与简单检索，检索方式普遍依赖关键词匹配或固定分类筛选。这类系统的主要局限在于两点。其一，检索停留在词面匹配层面，无法理解描述之间的语义等价关系，导致匹配召回率与准确率不高。其二，信息录入多依赖固定表单与分类，对自由文本描述的支持较弱，用户描述习惯的差异会直接影响检索效果。")
body("近年来，随着大模型技术的发展，已有研究开始探索将自然语言处理技术引入垂直信息管理场景，以改善传统的检索与匹配方式。但在校园失物招领这一具体场景中，将大模型语义匹配作为系统核心能力，并系统化地设计召回、精排与对比实验的技术方案仍然相对缺乏。本课题正是在这一背景下，聚焦校园失物招领的语义匹配需求，设计并实现一个以语义匹配为核心的 AI 失物招领系统。")

h1("3．主要研究内容")
h2("3.1 系统功能研究")
body("本系统旨在为校园失物招领提供一个以语义匹配为核心的完整解决方案。围绕失物登记、寻物检索、语义匹配、认领管理这一核心流程，系统规划了八个功能模块，系统功能模块图如图3-1所示。")
figure("图3-1_系统功能模块图.png", "图3-1 系统功能模块图", 15)
body("用户管理模块提供用户的注册、登录、个人信息维护与密码管理功能，并区分失主、拾到者和系统管理员三类角色，为后续业务流程提供身份基础。")
body("失物登记模块供拾到者登记失物信息，包括物品名称、类别、颜色、品牌、特征描述、拾取地点、拾取时间以及自由文本描述等字段。其中自由文本描述是语义匹配的主要输入来源。物品图片上传作为后续展望功能，暂不纳入首期范围。")
body("寻物检索模块供失主通过自然语言描述发起寻物检索，例如一个蓝色的不锈钢保温杯，昨天在二食堂丢的。系统对描述进行结构化信息抽取，并调用语义匹配引擎返回按匹配度排序的候选失物列表。")
body("语义匹配引擎是本系统最核心的技术模块，负责失物登记信息与寻物描述之间的智能配对。该模块采用多路召回与大模型精排的两阶段架构。多路召回包括基于关键词和属性的精确召回、基于语义向量的语义召回，两条路径并行召回候选集合，兼顾精确匹配与语义泛化。大模型精排对召回得到的候选集合，利用大模型对每一条寻物描述与失物登记的配对进行语义一致性判断与匹配打分，输出最终的排序结果与匹配理由。")
body("认领管理模块支持失主对候选失物发起认领申请，包括身份核验与认领状态流转，状态包括待认领、认领中、已认领和未认领，形成完整的认领闭环。")
body("消息通知模块在语义匹配引擎发现高匹配度的失物与寻物信息时，自动向双方推送通知，实现失物招领的主动匹配。")
body("数据统计模块对失物数量、找回率、匹配准确率、各类物品分布等指标进行统计与可视化，为系统的效果评估与后续优化提供数据支撑。")
body("后台管理模块供管理员对失物信息、用户、认领记录等进行审核与管理，保障系统内容与流程的规范性。")
body("上述八个模块以语义匹配引擎为核心相互协同，共同构成从失物登记到智能匹配再到认领完成的完整业务流程闭环。")

h2("3.2 系统用例研究")
body("本系统的主要参与者包括失主、拾到者与系统管理员三类角色，系统用例图如图3-2所示。")
figure("图3-2_系统用例图.png", "图3-2 系统用例图", 14)
body("失主即寻物人的核心用例包括，注册登录、发布寻物描述、以自然语言检索失物、查看语义匹配结果与匹配度排序、对候选失物发起认领申请、配合身份核验、接收匹配通知。")
body("拾到者即失物发布者的核心用例包括，注册登录、登记失物信息、查看并维护已登记的失物、接收寻物匹配通知、配合完成认领交接。")
body("系统管理员的核心用例包括，审核失物与认领信息、管理用户与角色、维护物品类别等基础数据、查看系统统计报表。")
body("三类角色通过语义匹配引擎这一核心能力被有机串联起来。失主以自然语言描述需求，拾到者以自由文本登记失物，语义匹配引擎在二者之间建立智能关联，管理员则保障流程的规范与可信。")

h1("4．研究方案")
h2("4.1 研究方法")
body("文献研究法。在项目初期，广泛查阅大语言模型、语义向量表示、向量检索与信息检索重排等方向的国内外文献与开源项目，深入理解表示型召回与交互型精排的技术原理，为系统设计奠定理论基础。")
body("系统设计与建模法。采用自顶向下的设计思想，对系统进行整体规划。运用 UML 工具绘制系统架构图、用例图、核心业务流程图与时序图，清晰表达系统的模块构成、交互逻辑与数据流转，尤其是语义匹配引擎内部的召回与精排流程。")
body("实验与对比分析法。构建校园失物招领语义匹配数据集，设计对比实验，将传统关键词匹配、向量语义匹配、大模型精排三种方案在同一数据集上进行评测，以召回率、准确率、平均排序倒数等指标量化验证语义匹配方案的有效性。")

h2("4.2 技术路线")
body("本系统采用前后端分离、双后端与向量检索相结合的总体架构，语义匹配引擎的两阶段流程如图4-1所示，系统总体架构如图4-2所示。")
figure("图4-1_语义匹配引擎两阶段流程图.png", "图4-1 语义匹配引擎两阶段流程图", 10)
figure("图4-2_系统总体架构图.png", "图4-2 系统总体架构图", 14)
body("前端采用 Vue.js 框架构建用户界面，负责用户交互、失物与寻物信息的提交与展示、匹配结果的排序呈现与可视化。Vue 组件化、声明式的开发模型便于高效构建响应式界面。")
body("业务后端采用 SpringBoot 作为核心框架，负责用户注册登录、失物登记、认领流程、消息通知等业务逻辑编排，并作为系统各模块之间以及外部依赖调用的统一入口。Java 后端与 Python AI 后端通过 RESTful API 进行通信。")
body("AI 后端采用 Flask 搭建推理服务，承载语义匹配引擎的核心能力。具体包括三部分。一是语义向量化，使用开源中文语义向量模型 bge-m3 或 bge-small-zh，将失物登记文本与寻物描述编码为语义向量。二是向量检索，使用 FAISS 构建向量索引，实现语义向量的近似最近邻检索。三是大模型精排，使用开源大模型 Qwen 系列对召回候选进行语义一致性判断与匹配打分，在本地算力不足时，退化为调用云端大模型 API 完成精排，保证方案的可行性与可降级性。")
body("数据存储方面，采用 MySQL 作为关系型数据库，存储用户、失物、认领记录等结构化业务数据。采用 Redis 作为缓存与消息队列，缓存高频访问的语义匹配结果，缓解数据库压力，并对耗时的语义匹配任务进行异步解耦，优化用户体验。")
body("系统总体技术路线遵循多路召回与大模型精排的两阶段语义匹配流程。寻物描述经结构化抽取后，同时触发关键词属性精确召回与语义向量召回，召回结果合并去重后交由大模型精排打分，最终返回按匹配度排序的候选列表。")

h1("5．进度安排，预期达到的目标")
body("本课题的整体进度分为四个阶段，进度安排如图5-1所示。")
body("2026年11月1日至2026年11月30日，准备与技术预研阶段。深入研究大模型、语义向量表示与向量检索的相关文献，完成技术选型论证。搭建前端、Java 后端、Python AI 后端及 MySQL 与 Redis 的开发环境。完成语义向量模型与 FAISS 的基础部署与验证测试。")
body("2026年12月1日至2027年3月1日，核心功能开发阶段。构建校园失物招领语义匹配数据集。实现 Python AI 后端的向量化与向量检索接口，以及大模型精排接口。搭建前后端系统骨架，完成用户管理、失物登记、寻物检索等核心业务功能，打通从描述输入到语义召回、精排、结果返回的完整链路。本阶段预期目标是为三月份的中期答辩准备一个可演示原型，能够展示完整的语义匹配流程。")
body("2027年3月1日至2027年4月30日，系统完善与对比实验阶段。完善认领管理、消息通知、数据统计等模块。开展关键词匹配、向量语义匹配与大模型精排的对比实验，量化评估匹配效果并进行优化。进行界面优化、性能测试与缺陷修复。本阶段预期目标是完成一个功能完善、稳定可靠的系统，并获得对比实验的完整评测结果。")
body("2027年5月1日至2027年5月31日，论文撰写与答辩阶段。系统整理项目成果与实验数据，撰写毕业设计论文。制作结题答辩演示文稿，反复演练系统演示流程。本阶段预期目标是提交一份高质量的毕业设计论文，顺利完成毕业答辩。")
figure("图5-1_进度安排甘特图.png", "图5-1 进度安排甘特图", 15)

h1("6．课题已具备和所需的条件、经费")
body("开发工具包括 IntelliJ IDEA、VS Code、Postman、Git、Docker Desktop。运行环境包括 JDK、Maven、Node.js、Python 及 PyTorch、Windows 11 与 Ubuntu 22.04。开源模型与框架方面，可以通过 Hugging Face、ModelScope 等开源社区获取 bge 系列语义向量模型与 Qwen 系列大模型，并使用 FAISS 向量库。数据资源方面，校园失物招领描述语料可以通过模拟构造、公开数据采集与人工标注相结合的方式自建，规模可控。经费方面，本课题全程采用开源模型本地部署，无需支付模型调用费用，无大额经费需求。若本地算力不足需要调用云端大模型 API，可能存在少量按量计费的调用开销，可以控制在较小预算内。")

h1("7．研究过程中可能遇到的困难和问题，解决的措施")
h2("7.1 语义匹配数据集构建与标注的成本")
body("校园失物招领场景缺少现成的公开标注数据集，构建用于评测与调优的语义匹配数据集需要一定的人力与时间成本。")
body("解决措施，采用模拟构造、模板扩充与人工标注相结合的方案。先基于真实失物招领描述归纳生成一批正负样本对，再通过少量人工校对保证标注质量。同时采用对比学习等方法，在小样本基础上充分利用预训练模型的语义先验，降低对大规模标注的依赖。")
h2("7.2 大模型本地部署的算力限制")
body("大模型精排环节若采用本地部署，对显存与内存有一定要求，个人电脑可能在资源上受限，影响精排的推理速度。")
body("解决措施，精排环节优先采用参数规模较小的开源模型或经量化的版本，在算力不足时，将精排环节降级为调用云端大模型 API，保证核心功能不受影响。语义召回环节采用的语义向量模型较为轻量，CPU 即可高效运行，是本系统稳定运行的基础。")
h2("7.3 异构多模块系统集成的复杂性")
body("系统包含前端、Java 业务后端、Python AI 后端以及 MySQL 与 Redis 等多个异构模块，模块间通过 RESTful API 通信，集成过程中可能出现接口定义不一致、数据格式不匹配、跨语言调试困难等问题。")
body("解决措施，在开发初期优先定义统一、清晰的 API 接口规范，明确请求参数、响应格式与错误码。集成前对每个模块进行独立的单元测试与接口测试。针对语义匹配任务耗时较长的特点，采用 Redis 队列进行异步解耦，避免前端请求超时。")

h1("8．主要参考文献")
refs = [
    "[1] Vaswani A, Shazeer N, Parmar N, et al. Attention is All You Need. In: Advances in Neural Information Processing Systems. 2017: 5998-6008.",
    "[2] Devlin J, Chang M W, Lee K, et al. BERT: Pre-training of Deep Bidirectional Transformers for Language Understanding. In: Proceedings of NAACL-HLT. 2019: 4171-4186.",
    "[3] Brown T B, Mann B, Ryder N, et al. Language Models are Few-Shot Learners. In: Advances in Neural Information Processing Systems. 2020, 33: 1877-1901.",
    "[4] Reimers N, Gurevych I. Sentence-BERT: Sentence Embeddings using Siamese BERT-Networks. In: Proceedings of EMNLP-IJCNLP. 2019: 3982-3992.",
    "[5] Xiao S, Liu Z, Zhang P, et al. C-Pack: Packaged Resources To Advance General Chinese Embedding. In: Proceedings of the 47th International ACM SIGIR Conference. 2024: 1337-1346.",
    "[6] Chen J, Xiao S, Zhang P, et al. BGE M3-Embedding: Multi-Lingual, Multi-Functionality, Multi-Granularity Text Embeddings Through Self-Knowledge Distillation. arXiv preprint arXiv:2402.03216. 2024.",
    "[7] Bai J, Bai S, Chu Y, et al. Qwen Technical Report. arXiv preprint arXiv:2309.16609. 2023.",
    "[8] Qwen Team. Qwen2.5 Technical Report. arXiv preprint arXiv:2412.15115. 2024.",
    "[9] Nogueira R, Cho K. Passage Re-ranking with BERT. arXiv preprint arXiv:1901.04085. 2019.",
    "[10] Robertson S, Zaragoza H. The Probabilistic Relevance Framework: BM25 and Beyond. Foundations and Trends in Information Retrieval. 2009, 3(4): 333-389.",
    "[11] Johnson J, Douze M, Jégou H. Billion-scale Similarity Search with GPUs. IEEE Transactions on Big Data. 2019, 7(3): 535-547.",
    "[12] Wang J, Yi X, Guo R, et al. Milvus: A Purpose-Built Vector Data Management System. In: Proceedings of the 2021 International Conference on Management of Data (SIGMOD). 2021: 2614-2627.",
    "[13] Karpukhin V, Oğuz B, Min S, et al. Dense Passage Retrieval for Open-Domain Question Answering. In: Proceedings of EMNLP. 2020: 6769-6781.",
    "[14] Lewis P, Perez E, Piktus A, et al. Retrieval-Augmented Generation for Knowledge-Intensive NLP Tasks. In: Advances in Neural Information Processing Systems. 2020, 33: 9459-9474.",
    "[15] Gao L, Ma X, Lin J, et al. Precise Zero-Shot Dense Retrieval without Relevance Labels. In: Proceedings of the 61st Annual Meeting of the ACL. 2023: 1762-1777.",
    "[16] 【待补】中文文献，在知网检索失物招领系统设计与实现相关论文 1 到 2 篇。",
    "[17] 【待补】中文文献，在知网检索语义匹配或向量检索或大模型信息检索相关论文 1 到 2 篇。",
]
for r in refs:
    ref(r)

doc.save(OUT)
print("SAVED:", OUT)
