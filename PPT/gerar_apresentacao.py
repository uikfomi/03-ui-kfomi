"""Gera os slides N2 a partir dos mockups versionados (python-pptx e Pillow)."""

from pathlib import Path

from PIL import Image
from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_SHAPE
from pptx.enum.text import MSO_ANCHOR, PP_ALIGN
from pptx.util import Inches, Pt


ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "PPT" / "apresentacao-uikfomi-n2.pptx"
IMG = ROOT / "docs" / "ui-ux" / "mockups"
LOGO = ROOT / "src" / "main" / "resources" / "images" / "logo-uikfomi.jpg"
CREME, VINHO, OURO, TEXTO, BRANCO, CINZA = (
    "F8F5F1", "8B1E24", "FFB300", "1F2937", "FFFFFF", "6B7280"
)


def cor(valor):
    return RGBColor.from_string(valor)


def caixa(slide, x, y, w, h, fill, radius=False, line=None):
    forma = slide.shapes.add_shape(
        MSO_SHAPE.ROUNDED_RECTANGLE if radius else MSO_SHAPE.RECTANGLE,
        Inches(x), Inches(y), Inches(w), Inches(h),
    )
    forma.fill.solid()
    forma.fill.fore_color.rgb = cor(fill)
    forma.line.fill.background() if line is None else None
    if line:
        forma.line.color.rgb = cor(line)
    return forma


def texto(slide, value, x, y, w, h, size=20, color=TEXTO, bold=False,
          align=PP_ALIGN.LEFT, valign=MSO_ANCHOR.TOP):
    shape = slide.shapes.add_textbox(Inches(x), Inches(y), Inches(w), Inches(h))
    tf = shape.text_frame
    tf.clear()
    tf.word_wrap = True
    tf.margin_left = tf.margin_right = Inches(0.03)
    tf.margin_top = tf.margin_bottom = Inches(0.02)
    tf.vertical_anchor = valign
    p = tf.paragraphs[0]
    p.text = value
    p.alignment = align
    p.font.name = "Aptos"
    p.font.size = Pt(size)
    p.font.bold = bold
    p.font.color.rgb = cor(color)
    return shape


def imagem(slide, path, x, y, w, h):
    """Encaixa a imagem inteira, sem distorcer ou cortar."""
    with Image.open(path) as im:
        largura, altura = im.size
    scale = min(w / largura, h / altura)
    nw, nh = largura * scale, altura * scale
    slide.shapes.add_picture(str(path), Inches(x + (w - nw) / 2),
                             Inches(y + (h - nh) / 2), width=Inches(nw),
                             height=Inches(nh))


def base(prs, titulo, etapa, pessoa, duracao):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    slide.background.fill.solid()
    slide.background.fill.fore_color.rgb = cor(CREME)
    caixa(slide, 0, 0, 13.333, 0.14, VINHO)
    texto(slide, f"{etapa:02d}  /  PITCH N2", 0.63, 0.34, 4, 0.3, 11, VINHO, True)
    texto(slide, titulo, 0.63, 0.77, 11.8, 0.64, 30, VINHO, True)
    caixa(slide, 0.65, 1.52, 0.7, 0.06, OURO)
    caixa(slide, 0.64, 7.05, 12.05, 0.012, "D5C9C3")
    texto(slide, "UI K'FOMI  •  N2", 0.65, 7.12, 4, 0.2, 9, CINZA, True)
    texto(slide, f"{pessoa}  •  {duracao}", 9.1, 7.10, 3.55, 0.22, 10,
          VINHO, True, PP_ALIGN.RIGHT)
    return slide


def card(slide, x, y, w, h, titulo, descricao, accent=VINHO):
    caixa(slide, x, y, w, h, BRANCO, True)
    caixa(slide, x + 0.18, y + 0.23, 0.08, 0.45, accent)
    texto(slide, titulo, x + 0.38, y + 0.23, w - 0.6, 0.48, 19, accent, True)
    texto(slide, descricao, x + 0.38, y + 0.85, w - 0.72, h - 1.0, 16, TEXTO)


def gerar():
    prs = Presentation()
    prs.slide_width = Inches(13.333)
    prs.slide_height = Inches(7.5)

    s = base(prs, "Ui K'Fomi", 1, "John", "1 min")
    texto(s, "Da vitrine à cozinha,\num fluxo conectado.", 0.7, 1.92, 7.2, 1.45,
          32, TEXTO, True)
    texto(s, "Aplicação desktop para integrar a experiência do cliente à operação de uma salgaderia.",
          0.72, 3.55, 6.5, 0.85, 20)
    caixa(s, 0.7, 5.05, 6.65, 0.98, BRANCO, True)
    texto(s, "JOHN   •   JÚLIO   •   JOÃO   •   LUANA   •   ARTHUR",
          0.95, 5.35, 6.1, 0.38, 15, VINHO, True, PP_ALIGN.CENTER)
    imagem(s, LOGO, 8.42, 1.75, 3.65, 3.65)
    texto(s, "PROJETO DE SOFTWARE  |  APRESENTAÇÃO N2", 8.05, 5.68, 4.45,
          0.32, 11, CINZA, True, PP_ALIGN.CENTER)

    s = base(prs, "Problema e solução", 2, "Luana", "2 min")
    card(s, 0.68, 1.85, 5.2, 1.85, "O problema",
         "Pedidos e operação dispersos dificultam o acompanhamento e repetem informações.")
    card(s, 0.68, 3.95, 5.2, 1.85, "A proposta",
         "Uma experiência integrada para cliente, atendimento, cozinha e gestão.", OURO)
    caixa(s, 6.22, 1.85, 6.4, 4.55, BRANCO, True)
    imagem(s, IMG / "mockup-login.jpeg", 6.42, 2.08, 6.0, 3.5)
    texto(s, "Mockup conceitual • identidade acolhedora e navegação clara",
          6.47, 5.72, 5.9, 0.42, 13, CINZA, False, PP_ALIGN.CENTER)

    s = base(prs, "Tecnologia, arquitetura e POO", 3, "João", "2 min")
    texto(s, "Java  •  JavaFX  •  MySQL  •  JDBC  •  HikariCP  •  Maven",
          0.7, 1.88, 11.8, 0.42, 18, VINHO, True)
    for i, (title, desc) in enumerate([
        ("VIEW", "JavaFX / FXML"), ("CONTROLLER", "coordena a tela"),
        ("SERVICE", "regras de negócio"), ("DAO", "persistência JDBC"),
    ]):
        x = 0.7 + i * 3.15
        caixa(s, x, 2.52, 2.84, 1.10, BRANCO, True)
        texto(s, title, x + 0.14, 2.72, 2.55, 0.30, 15, VINHO, True, PP_ALIGN.CENTER)
        texto(s, desc, x + 0.12, 3.12, 2.60, 0.25, 12, TEXTO, False, PP_ALIGN.CENTER)
    texto(s, "Model: domínio  •  records: transporte de dados (papel semelhante a DTO)",
          0.75, 3.90, 11.9, 0.40, 16, TEXTO, True, PP_ALIGN.CENTER)
    card(s, 0.72, 4.52, 3.83, 1.70, "Encapsulamento",
         "Campos privados em Usuario.")
    card(s, 4.75, 4.52, 3.83, 1.70, "Herança",
         "UsuarioAdmin e UsuarioCliente.")
    card(s, 8.78, 4.52, 3.83, 1.70, "Polimorfismo",
         "Estratégias de desconto.")

    s = base(prs, "Funcionalidades principais", 4, "Arthur", "2 min")
    imagens = [
        ("VITRINE", "mockup-vitrine.jpeg", "Catálogo e carrinho"),
        ("CHECKOUT", "mockup-checkout-pix.jpeg", "PIX conforme configuração"),
        ("OPERAÇÃO", "mockup-admin-cozinha.jpeg", "Cozinha e administração"),
    ]
    for i, (titulo, caminho, legenda) in enumerate(imagens):
        x = 0.68 + 4.22 * i
        caixa(s, x, 1.93, 3.98, 3.24, BRANCO, True)
        imagem(s, IMG / caminho, x + 0.14, 2.08, 3.70, 2.05)
        texto(s, titulo, x + 0.18, 4.23, 3.60, 0.3, 14, VINHO, True)
        texto(s, legenda, x + 0.18, 4.62, 3.60, 0.32, 14)
    texto(s, "Cupons e Clube VIP  •  Assistente MySQL  •  Estoque e vendas",
          0.78, 5.57, 11.8, 0.46, 18, VINHO, True, PP_ALIGN.CENTER)
    texto(s, "Imagens: mockups conceituais, não capturas de dados reais.",
          0.85, 6.28, 11.65, 0.32, 12, CINZA, False, PP_ALIGN.CENTER)

    s = base(prs, "Desafios e aprendizados", 5, "Júlio", "2 min")
    card(s, 0.7, 1.93, 5.95, 1.72, "Integração e regras",
         "Camadas separadas e transações para vendas e estoque.")
    card(s, 0.7, 3.91, 5.95, 1.72, "Distribuição",
         "Fat JAR com nativos separados para macOS, Windows e Linux.", OURO)
    caixa(s, 7.05, 1.93, 5.58, 3.7, VINHO, True)
    texto(s, "91", 7.38, 2.17, 2.0, 1.12, 58, OURO, True)
    texto(s, "testes passaram", 9.14, 2.57, 3.13, 0.42, 21, BRANCO, True)
    texto(s, "JavaFX + MySQL habilitados na última suíte completa.",
          7.42, 3.50, 4.85, 0.67, 19, BRANCO)
    texto(s, "JAR executado em Linux; macOS e Windows ainda exigem teste ao vivo.",
          7.42, 4.57, 4.85, 0.70, 14, BRANCO)
    texto(s, "Aprendizado: versionar, integrar, testar e comunicar limites.",
          0.85, 6.16, 11.6, 0.45, 17, TEXTO, True, PP_ALIGN.CENTER)

    s = base(prs, "Próximos passos", 6, "John", "1 min")
    texto(s, "Um sistema integrado.\nUma equipe, várias perspectivas.",
          0.72, 1.92, 7.4, 1.1, 28, TEXTO, True)
    for i, linha in enumerate([
        "Validar a execução em macOS e Windows",
        "Ampliar acessibilidade e cobertura de testes",
        "Revisar autenticação e segurança para produção",
    ]):
        caixa(s, 0.75, 3.36 + i * 0.78, 0.13, 0.13, OURO, True)
        texto(s, linha, 1.05, 3.20 + i * 0.78, 7.1, 0.5, 20)
    imagem(s, LOGO, 9.2, 2.0, 2.85, 2.85)
    texto(s, "OBRIGADO!", 8.77, 5.20, 3.75, 0.5, 24, VINHO, True, PP_ALIGN.CENTER)
    texto(s, "A seguir: demonstração prática • 3 min",
          0.76, 6.13, 8, 0.45, 17, VINHO, True)

    prs.save(OUT)
    print(f"Gerado: {OUT} ({len(prs.slides)} slides)")


if __name__ == "__main__":
    gerar()
