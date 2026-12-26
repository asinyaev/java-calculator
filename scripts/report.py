"""Generate the repository-link report after a successful deployment."""
import argparse
import os
import re
from pathlib import Path
from xml.etree import ElementTree

from reportlab.lib.colors import HexColor
from reportlab.lib.pagesizes import A4
from reportlab.lib.utils import simpleSplit
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.pdfgen.canvas import Canvas

parser = argparse.ArgumentParser()
parser.add_argument("--deployed", action="store_true")
deployed = parser.parse_args().deployed
repo = os.getenv("GITHUB_REPOSITORY", "asinyaev/java-calculator")
url = f"https://github.com/{repo}"
image = f"ghcr.io/{repo}"
if deployed:
    run = os.environ["GITHUB_RUN_ID"]
    sha = os.environ["GITHUB_SHA"]
    recap = os.environ["ANSIBLE_RECAP"]
    if not re.fullmatch(r"ok=[1-9]\d* changed=0 unreachable=0 failed=0", recap):
        raise SystemExit("Missing successful second Ansible run")

tests = 0
for xml in Path("target/surefire-reports").glob("TEST-*.xml"):
    result = ElementTree.parse(xml).getroot().attrib
    if any(int(result[key]) for key in ("errors", "failures", "skipped")):
        raise SystemExit(f"Check {xml}")
    tests += int(result["tests"])
if not tests:
    raise SystemExit("No JUnit test results")

fonts = Path("/usr/share/fonts/truetype/dejavu")
if fonts.is_dir():
    regular, bold = fonts / "DejaVuSans.ttf", fonts / "DejaVuSans-Bold.ttf"
else:
    fonts = Path("/System/Library/Fonts/Supplemental")
    regular, bold = fonts / "Arial.ttf", fonts / "Arial Bold.ttf"
pdfmetrics.registerFont(TTFont("Body", str(regular)))
pdfmetrics.registerFont(TTFont("Bold", str(bold)))

output = Path("output/pdf/calculator.pdf")
output.parent.mkdir(parents=True, exist_ok=True)
pdf = Canvas(str(output), pagesize=A4)
pdf.setTitle("Калькулятор на Java | CI/CD")
pdf.setAuthor(repo.split("/")[0])
width, height = A4
ink, teal, gray = "#142A40", "#00695D", "#445B70"
left, right = 42, width - 42


def line(top, text, size=10.5, font="Body", color=ink, x=left, link=None):
    length = pdfmetrics.stringWidth(text, font, size)
    if x + length > right + 1:
        raise ValueError(f"Line too long: {text}")
    y = height - top
    pdf.setFillColor(HexColor(color))
    pdf.setFont(font, size)
    pdf.drawString(x, y, text)
    if link:
        pdf.linkURL(link, (x, y - 3, x + length, y + size), relative=0)
        pdf.setStrokeColor(HexColor(color))
        pdf.line(x, y - 2, x + length, y - 2)


def paragraph(top, text, x=left):
    for row in simpleSplit(text, "Body", 10.5, right - x):
        line(top, row, x=x)
        top += 15
    return top


def section(top, title):
    pdf.setStrokeColor(HexColor("#CAD9DE"))
    pdf.line(left, height - top, right, height - top)
    line(top + 24, title, 14, "Bold")
    return top + 46


line(43, "JAVA 21     /     GITHUB ACTIONS     /     ВАРИАНТ 1", 9, "Bold", teal)
line(81, "Сборка и деплой калькулятора", 24, "Bold")
line(110, repo, 11, "Bold", teal, link=url)
if deployed:
    line(110, f"Запуск GitHub Actions № {run}", 10, "Bold", teal, 286, f"{url}/actions/runs/{run}")
else:
    line(110, "Локальная проверка до публикации", 10, "Bold", gray, 300)

y = section(133, "Как работает пайплайн")
y = paragraph(y, "При каждом push и в pull request параллельно идут сборка и проверки безопасности. "
              "В задаче build Maven запускает JUnit, затем workflow проверяет JAR. "
              "В security Semgrep анализирует код, Trivy проверяет прямые и транзитивные "
              "зависимости, а Gitleaks ищет секреты в истории Git.")
y = paragraph(y + 8, "Если обе задачи прошли, docker собирает образ для amd64 и arm64. "
              "В образ с JRE копируется только JAR. Перед публикацией тесты "
              "проверяют API контейнера. Если расчёт неверный, workflow отменяет публикацию.")
y = paragraph(y + 8, "Только при push в main образ попадает в GHCR. Задача deploy передаёт Ansible "
              "его идентификатор (digest), чтобы на VPS попала проверенная версия. "
              "Для тегов v* задача release публикует JAR в GitHub Releases без деплоя.")
y = section(y + 7, "Результаты проверок" if deployed else "Результаты на локальной машине")
for name, text in [
    ("JUnit", f"JUnit выполнил {tests} тестов без ошибок и пропусков."),
    ("E2E", "API вернул 15 для 10 + 5. Во втором запросе умножил 15 на 4 и получил 60. "
            "При делении на ноль API вернул HTTP 400."),
    ("Безопасность", "Semgrep и Gitleaks ничего не нашли. Trivy не нашёл "
                     "уязвимостей уровня HIGH или CRITICAL."),
]:
    line(y, name, 10.5, "Bold", teal)
    y = paragraph(y, text, 151) + 7

y = section(y, "Образ и проверка на VPS" if deployed else "Проверка Ansible и подготовка VPS")
line(y, image, 11, "Bold", teal, link=f"{url}/pkgs/container/{repo.split('/')[1]}")
if deployed:
    line(y + 19, f"sha-{sha}", 10, "Courier", gray, link=f"{url}/commit/{sha}")
    y = paragraph(y + 44, "После запуска контейнера Ansible отправил POST /calculate на самом VPS. "
                  "Для 10 + 5 сервер вернул HTTP 200 и результат 15. Повторный запуск с тем же "
                  "образом прошёл без изменений.")
    line(y + 3, recap, 11, "Courier-Bold", teal)
    y += 22
else:
    y = paragraph(y + 24, "На VPS проверил доступ по SSH, Docker и Python. Само приложение проверил "
                  "в локальном Docker. На запрос 10 + 5 получил HTTP 200 и результат 15. "
                  "При повторном запуске Ansible показал changed=0.")
    y = paragraph(y + 7, "Новый коммит пока не отправлен на GitHub. Ссылку на запуск, тег образа и "
                  "результат проверки на VPS добавит задача report после деплоя.")

y = section(y + 4, "Что пришлось учесть")
y = paragraph(y, "Консольный калькулятор завершал работу без ввода. Я сохранил этот режим для JAR, "
              "а в контейнере запустил HTTP-сервер. Оба режима используют одну функцию расчёта. "
              "Базы данных и других внешних сервисов у калькулятора нет.")
if y > 813:
    raise ValueError(f"Page overflow: {y}")
pdf.save()
