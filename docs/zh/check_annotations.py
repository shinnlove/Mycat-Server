"""核对生产 Java 的词法等价性与中文方法注释覆盖。依赖及命令见源码导读末页。"""
import argparse
from collections import Counter, defaultdict
from pathlib import Path
import re
import subprocess
import sys

from tree_sitter import Language, Parser
import tree_sitter_java

BASELINE = "65f8d8beb752f935752f2a0eec0ab017facab9ef"
SOURCE = "src/main/java/"
METHODS = {"method_declaration", "constructor_declaration"}
COMMENTS = {"block_comment", "line_comment"}
PUNCTUATION = re.compile(rb"^[{}\[\]();,.]+$")
HAN = re.compile(r"[\u3400-\u9fff]")
PARSER = Parser(Language(tree_sitter_java.language()))


def git(root, *args):
    return subprocess.check_output(["git", "-C", str(root), *args])


def inspect(source):
    """按声明顺序编号。嵌套方法独立，注释或实现行均不从内层传播到外层。"""
    root = PARSER.parse(source).root_node
    if root.has_error:
        raise ValueError("Java 语法树包含错误节点")

    tokens, methods, owners = [], [], {}

    def visit(node, owner=None, depth=0):
        kind = node.type
        if kind in COMMENTS:
            if owner is not None:
                methods[owner]["notes"].append(source[node.start_byte:node.end_byte])
            return

        if kind in METHODS and node.child_by_field_name("body") is not None:
            owner = len(methods)
            depth += 1
            unit = {"notes": [], "lines": set()}
            methods.append(unit)
            # 紧邻声明并独占一行起始位置的注释可以说明此方法，包含 @Override 等注解。
            prev = node.prev_named_sibling
            start = node.start_point.row
            while prev is not None and prev.type in COMMENTS and start - prev.end_point.row <= 2:
                line_start = source.rfind(b"\n", 0, prev.start_byte) + 1
                if source[line_start:prev.start_byte].strip():
                    break
                unit["notes"].append(source[prev.start_byte:prev.end_byte])
                start = prev.start_point.row
                prev = prev.prev_named_sibling

        if not node.child_count:
            value = source[node.start_byte:node.end_byte]
            tokens.append((kind, value))
            if owner is not None and value and not PUNCTUATION.fullmatch(value):
                for row in range(node.start_point.row, node.end_point.row + 1):
                    if row not in owners or depth > owners[row][0]:
                        owners[row] = (depth, owner)
            return
        for child in node.children:
            visit(child, owner, depth)

    visit(root)
    for row, (_, owner) in owners.items():
        methods[owner]["lines"].add(row)
    return tokens, methods


def has_chinese(comments):
    return any(len(HAN.findall(c.decode("utf8"))) >= 3 for c in comments)


def measure(before, after):
    original, old_methods = inspect(before)
    revised, new_methods = inspect(after)
    if original != revised or len(old_methods) != len(new_methods):
        raise ValueError("非注释 Java token 或方法结构发生变化")
    result = Counter(files=1, changed=int(before != after))
    for old, new in zip(old_methods, new_methods):
        lines = len(old["lines"])
        added = Counter(new["notes"]) - Counter(old["notes"])
        result["methods"] += 1
        result["lines"] += lines
        if has_chinese(old["notes"]):
            result["baseline"] += lines
        if has_chinese(new["notes"]):
            result["covered"] += lines
            result["covered_methods"] += 1
        if has_chinese(added):
            result["added"] += lines
            result["added_methods"] += 1
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base", default=BASELINE, help="比对基线，默认使用导读对应的提交")
    options = parser.parse_args()
    root = Path(__file__).resolve().parents[2]
    names = git(root, "ls-tree", "-rz", "--name-only", options.base, "--", SOURCE).decode().split("\0")
    paths = sorted(name for name in names if name.endswith(".java"))
    current = {str(p.relative_to(root)) for p in (root / SOURCE).rglob("*.java")}
    if set(paths) != current:
        sys.exit("Java 文件集合与基线不一致")
    totals, packages = Counter(), defaultdict(Counter)
    # 一次取得基线对象，避免在 876 个文件上逐一启动 git 子进程。
    contents = git(root, "archive", "--format=tar", options.base, "--", SOURCE)
    import io
    import tarfile
    with tarfile.open(fileobj=io.BytesIO(contents)) as archive:
        for path in paths:
            try:
                counts = measure(archive.extractfile(path).read(), (root / path).read_bytes())
            except ValueError as error:
                raise SystemExit(f"{path}: {error}") from error
            package = path.removeprefix(SOURCE + "io/mycat/").split("/")[0]
            packages[package if not package.endswith(".java") else "startup"].update(counts)
            totals.update(counts)
    print("package\tfiles\tchanged\tmethods\tcovered_methods\tadded_methods\tlines\tbaseline\tcovered\tadded")
    for name, counts in [*sorted(packages.items()), ("TOTAL", totals)]:
        print(name, *(counts[key] for key in ("files", "changed", "methods", "covered_methods", "added_methods",
                                               "lines", "baseline", "covered", "added")), sep="\t")


if __name__ == "__main__":
    main()
