#!/usr/bin/env python3
# Copyright (c) 2026 Vernacular contributors.
#
# This program and the accompanying materials are made available under the
# terms of the Eclipse Public License 2.0 which is available at
# https://www.eclipse.org/legal/epl-2.0.
#
# SPDX-License-Identifier: EPL-2.0
"""Writes a library for the Athenaeum example, of any size.

    athenaeum.py full.athenaeum                              # made up, as large as Project Gutenberg's catalog
    athenaeum.py --books 200 --writers 60 small.athenaeum    # made up, small
    athenaeum.py --from gutenberg.library full.athenaeum     # books and writers from Cambium's test data

Without --from, the books and writers are made up. What makes a large list hard to use is kept: the counts, how
many titles begin with "The", how many titles are used twice or more, how long they are, and that most writers have
one book but a few have hundreds. Employees, recordings, reading lists, branches, copies and loans are always made up.
The same options and seed give the same file, on every platform. Python 3.9 or later, without packages.

Vernacular doesn't include Project Gutenberg's catalog, as it names no license for it. --from takes a copy you have:
a gutenberg.library of version 2.4.0 of Cambium's library model.
"""
import argparse
import datetime
import random
import re
import sys
import xml.etree.ElementTree as ET

# What Project Gutenberg's catalog has in Cambium's test data, counted.
BOOKS, WRITERS, BORROWERS = 22565, 7204, 522
THE, A, AN = 0.340, 0.048, 0.008   # how many titles begin with each article
SHARED = 0.05                      # how many books have a title that another has too
ONE_BOOK = 0.70                    # how many writers have one book
TOP_WRITER = 0.073                 # how many of the books one "writer" has: Various
LONG_TITLE = 0.10                  # how many titles go on after a semicolon

FIRST = """Ada Agnes Albert Alice Amelia Andrew Anna Anthony Arthur Beatrice Benjamin Bertha Caleb Caroline Catherine
Charles Clara Constance Cornelius Daniel David Dorothy Edgar Edith Edmund Edward Eleanor Eliza Ellen Emily Ernest Esther
Eugene Florence Francis Frank Frederick George Gertrude Grace Hannah Harold Harriet Helen Henry Herbert Honor Horace Hugh
Ida Isaac Isabel Jacob James Jane John Joseph Josephine Julia Katharine Laura Lawrence Lewis Louisa Lucy Mabel Margaret
Maria Martha Mary Matthew Maud Nathaniel Olive Oliver Oscar Patrick Paul Peter Philip Rachel Ralph Rebecca Richard Robert
Rosa Ruth Samuel Sarah Sophia Stephen Susan Theodore Thomas Ursula Victor Violet Walter William Winifred André Zoë""".split()
LAST_START = """B B B Br Bl S S St Sh Sm M M Mac C C Cl Cr H H H W W Wh L L G G Gr P P R R D D F F Fl A A T T Tr K J E N O V U Y
Q Z É""".split()
LAST_MIDDLE = "a e i o u ar er or al el il an en in on ad ed ol am em ur ay".split()
LAST_END = """ber bridge by combe croft dale den der ding field ford gate ham hart hurst ington kins land ler ley ling
low man mer mond more ner ness nett ney row se sell shaw son stead ston ter thorpe ton vane ville ward well wick
wood worth""".split()
ADJECTIVE = """Amber Ancient Black Blind Broken Burning Crimson Curious Dark Distant Drowned Early Empty Enchanted Faithful Fallen
False Final Forgotten Frozen Gilded Golden Good Great Green Hidden Hollow Honest Idle Invisible Iron Last Lonely Long Lost
Merry Midnight Modern Nameless New Northern Old Open Painted Patient Quiet Red Restless Royal Secret Silent Silver Sleeping
Small Southern Stolen Stone Strange Sunken Tangled Third Twisted Uncertain Unwilling Vanishing Velvet Wandering White Wild
Winter Wooden Yellow Young""".split()
NOUN = """Admiral Almanac Anchor Apprentice Archer Atlas Balloon Banker Beacon Bell Bridge Builder Candle Captain Castle Cathedral
Chart Chronicle Clock Cloister Colony Compass Convict Cottage Countess Crown Daughter Diary Doctor Dragon Duchess Empire Engine
Falcon Farmer Ferry Fiddler Forest Fortune Garden Gate Ghost Governor Harbor Harvest Heiress Highway House Hunter Inn Island
Journey Judge Kingdom Ladder Lantern Letter Library Lighthouse Lion Mansion Map Meadow Merchant Mill Miner Mirror Mountain
Neighbor Novice Oak Orchard Orphan Painter Palace Parson Pilgrim Pilot Pirate Poet Prairie Prince Printer Prisoner Quarry Queen
Railway Raven Regiment River Road Sailor Schoolmaster Sea Sentinel Shepherd Ship Shore Soldier Spy Stranger Tailor Tavern
Teacher Thief Throne Tower Traveler Treasure Trial Tunnel Umbrella Valley Vicar Village Violin Voyage Watchman Well Widow
Willow Window Witness Workshop""".split()
PLACE = """Alderney Antwerp Avignon Bengal Bohemia Bristol Burgundy Cairo Calais Canton Ceylon Cornwall Cyprus Damascus Devon
Dublin Elba Fife Florence Ghent Granada Hanover Iceland Jamaica Java Kent Lapland Leith Lisbon Madeira Malta Norway Oporto
Patagonia Peru Quebec Riga Rouen Savoy Siam Sussex Tangier Thebes Tyrol Ulster Venice Verona Wessex York Zanzibar""".split()
SHARED_TITLES = """Poems|Essays|Short Stories|Letters|Memoirs|Fables|Sermons|Collected Works|Ballads|Plays|Travels|Tales|
Addresses|Verses|Sketches|Autobiography""".replace("\n", "").split("|")
SUBJECT = """being an account of what befell the author in|a true history of the late troubles in|with some remarks on the
customs of|together with a description of the coast of|a romance founded on the old records of|containing many particulars
never before printed about""".replace("\n", " ").split("|")
JOB = """Librarian|Cataloger|Archivist|Bookbinder|Reference librarian|Children's librarian|Clerk|Driver|Conservator|
Technician""".replace("\n", "").split("|")
PROFESSION = """Baker Carpenter Chemist Cook Dentist Editor Electrician Engineer Farmer Gardener Historian Illustrator Journalist
Lawyer Mason Mechanic Musician Nurse Optician Photographer Pilot Plumber Potter Student Surveyor Tailor Teacher Translator
Veterinarian Weaver""".split()
BRANCHES = ["Central", "Harborside", "Northgate", "Old Mill", "Riverside", "Hilltop", "Station Road", "Westfield", "Eastwick",
            "Orchard Park", "Southbank", "Lakeview"]
STREETS = ["High Street", "Mill Lane", "Station Road", "Church Walk", "Quay Street", "Park Avenue", "Orchard Way"]
CATEGORIES = ["Fiction", "Mystery", "ScienceFiction", "Poetry", "Biography", "History", "Science", "Travel"]
CONDITIONS = ["Good"] * 7 + ["Worn"] * 2 + ["Damaged"]
MEDIA = ["Disc", "Tape", "Vinyl", "Download"]

NAMESPACE = "http://www.humanfactor.com/vernacular/athenaeum/%s1.0.0"


class Chance(random.Random):
    """Random choices that only use random(), whose values Python promises to keep."""

    def below(self, n):
        return int(self.random() * n)

    def pick(self, values):
        return values[self.below(len(values))]

    def likely(self, probability):
        return self.random() < probability

    def between(self, low, high):
        return low + self.below(high - low + 1)

    def some(self, n, count):
        """`count` different numbers below `n`, in random order."""
        taken = {}
        while len(taken) < min(count, n):
            taken[self.below(n)] = True
        return list(taken)


# --- books and writers, made up -------------------------------------------------------------------------------

def made_up_writers(chance, count):
    writers, names = [], set()
    if count > 0:
        writers.append({"lastName": "Various"})
    while len(writers) < count:
        last = chance.pick(LAST_START) + chance.pick(LAST_MIDDLE) + chance.pick(LAST_END)
        first = chance.pick(FIRST)
        if chance.likely(0.4):
            first += f" {chance.pick('ABCDEFGHJLMPRSTW')}."
        if chance.likely(0.03):
            first = None   # some are known by one name
        if (first, last) in names:
            continue
        names.add((first, last))
        writer = {"firstName": first, "lastName": last}
        if chance.likely(0.56):
            writer["born"] = chance.between(1780, 1890)
            if chance.likely(0.95):
                writer["died"] = writer["born"] + chance.between(28, 92)
        writers.append(writer)
    return writers


def books_of_each(books, writers):
    """How many books each writer has: most have one, and a few have hundreds."""
    if writers == 0 or books == 0:
        return [0] * writers
    if books <= writers:
        return [1] * books + [0] * (writers - books)
    counts = [1] * writers
    left = books - writers
    prolific = max(1, writers - round(writers * ONE_BOOK))
    top = min(left, max(0, round(books * TOP_WRITER) - 1)) if prolific > 1 else left
    counts[0] += top
    left -= top
    weights = [(i + 2) ** -0.75 for i in range(1, prolific)]
    total, given = sum(weights), 0
    for i, weight in enumerate(weights, 1):
        share = int(left * weight / total)
        counts[i] += share
        given += share
    for i in range(left - given):   # what rounding down left over
        counts[1 + i % (prolific - 1)] += 1
    return counts


def title(chance):
    adjective, noun, other, place = chance.pick(ADJECTIVE), chance.pick(NOUN), chance.pick(NOUN), chance.pick(PLACE)
    name = chance.pick([
        f"{adjective} {noun}", f"{noun} of {place}", f"{adjective} {noun} of {place}", f"{noun} and the {other}",
        f"{noun}'s {other}", f"{adjective} {noun}'s {other}"])
    roll = chance.random()
    if roll < THE:
        name = "The " + name
    elif roll < THE + A + AN:
        name = ("An " if name[0] in "AEIOU" else "A ") + name
    elif roll < 0.62:
        name = chance.pick([f"{noun}s and {other}s", f"In the {adjective} {noun}", f"Letters from {place}", f"From {place} to {chance.pick(PLACE)}",
                            f"Beyond the {noun}", f"Mr. {chance.pick(LAST_START)}{chance.pick(LAST_END)}'s {noun}", f"History of {place}, Volume {chance.between(1, 9)}"])
    if chance.likely(LONG_TITLE):
        name += f"; {chance.pick(SUBJECT).strip()} {chance.pick(PLACE)} and {chance.pick(PLACE)}, in the year {chance.between(1600, 1899)}"
    return name


def made_up_books(chance, count, writers):
    counts = books_of_each(count, writers)
    by_writer = [writer for writer, books in enumerate(counts) for _ in range(books)]
    # Neither the catalog nor its writers are in any order.
    for i in range(len(by_writer) - 1, 0, -1):
        j = chance.below(i + 1)
        by_writer[i], by_writer[j] = by_writer[j], by_writer[i]
    used, books, shared = set(), [], round(count * SHARED)
    for i, writer in enumerate(by_writer):
        if i < shared:
            # A few titles, such as Poems, are used by many. The others that are shared are used by two.
            name = chance.pick(SHARED_TITLES) if i < shared * 0.15 else books[-1]["title"] if i % 2 else None
        else:
            name = None
        while name is None or (i >= shared and name in used):
            name = title(chance)
        used.add(name)
        books.append({"title": name, "writer": writer, "category": chance.pick(CATEGORIES),
                      "pages": chance.between(24, 900) if chance.likely(0.99) else None,
                      "year": chance.between(1800, 1925) if chance.likely(0.8) else None})
    for i in range(len(books) - 1, 0, -1):
        j = chance.below(i + 1)
        books[i], books[j] = books[j], books[i]
    return books


# --- books and writers from Cambium's test data ----------------------------------------------------------------

def clean(text):
    """A line of text: the catalog breaks some titles into lines, and has a few whose UTF-8 was read as Latin-1."""
    text = re.sub(r"\s+", " ", text or "").strip()
    try:
        text = text.encode("latin-1").decode("utf-8")
    except (UnicodeEncodeError, UnicodeDecodeError):
        pass
    return text or None


def number(text):
    return int(text) if text and text.isdigit() and int(text) > 0 else None


def converted(path):
    root = ET.parse(path).getroot()
    if not root.tag.endswith("}Library") or root.find("books") is None:
        sys.exit(f"{path} is not a library of Cambium's library model.")
    writers = [{"firstName": clean(writer.get("firstName")), "lastName": clean(writer.get("lastName")) or "Unknown",
                "born": number(writer.get("birthYear")), "died": number(writer.get("deathYear"))}
               for writer in root.findall("writers")]
    books = []
    for book in root.findall("books"):
        author = re.fullmatch(r"//@writers\.(\d+)", book.get("author", ""))
        if author is None:
            sys.exit(f"{path}: the book {book.get('title')!r} names its author as {book.get('author')!r}, not as version 2.4.0 does.")
        books.append({"title": clean(book.get("title")) or "Untitled", "writer": int(author[1]),
                      "category": book.get("category", "Mystery"), "pages": number(book.get("pages"))})
    borrowers = [{"firstName": clean(patron.get("firstName")), "lastName": clean(patron.get("lastName")) or "Unknown",
                  "profession": clean(patron.get("profession"))} for patron in root.findall("patrons")]
    return writers, books, borrowers


# --- the rest, always made up ----------------------------------------------------------------------------------

def somebody(chance):
    return {"firstName": chance.pick(FIRST), "lastName": chance.pick(LAST_START) + chance.pick(LAST_MIDDLE) + chance.pick(LAST_END)}


def employees(chance, count, branches, today):
    """A director, then a manager for each branch who reports to them, then staff who report to a manager."""
    staff = []
    for i in range(count):
        job = "Director" if i == 0 else "Branch manager" if i <= branches else chance.pick(JOB)
        manager = None if i == 0 else 0 if i <= branches else 1 + (i - 1) % branches
        staff.append({**somebody(chance), "jobTitle": job, "manager": manager,
                      "hired": today - datetime.timedelta(days=chance.between(30, 9000))})
    return staff


def circulation(chance, sizes, works, reference, blocked, today):
    """The branches, with their copies and loans. Somebody who is blocked has nothing on loan, and reference works stay."""
    branches = [{"copies": [], "loans": []} for _ in range(sizes.branches)]
    copies = []
    for i in range(sizes.copies if works and branches else 0):
        branch = chance.below(len(branches))
        copies.append((branch, len(branches[branch]["copies"])))
        # A tenth of the works have most of the copies, as everybody asks for those.
        work = chance.below(max(1, len(works) // 10)) if chance.likely(0.6) else chance.below(len(works))
        branches[branch]["copies"].append({"barcode": f"{branch + 1:02d}{i + 1:08d}", "work": work,
                                           "condition": chance.pick(CONDITIONS)})
    lent = [(branch, copy) for branch, copy in copies if branches[branch]["copies"][copy]["work"] not in reference]
    allowed = [i for i in range(sizes.borrowers) if i not in blocked]
    back = {}   # when each copy that was lent is back
    days = sorted(chance.between(1, 700) for _ in range(sizes.loans if lent and allowed else 0))
    for ago in reversed(days):
        borrowed = today - datetime.timedelta(days=ago)
        for _ in range(100):
            branch, copy = chance.pick(lent)
            if back.get((branch, copy), borrowed) <= borrowed:
                break
        else:
            continue   # nearly everything is out
        returned = borrowed + datetime.timedelta(days=chance.between(1, 30))
        if returned > today or chance.likely(0.02):
            returned = None
        back[branch, copy] = returned or datetime.date.max
        branches[branch]["loans"].append({"copy": copy, "borrower": chance.pick(allowed), "borrowed": borrowed,
                                          "due": borrowed + datetime.timedelta(days=21), "returned": returned})
    return branches


# --- the file --------------------------------------------------------------------------------------------------

def quoted(value):
    """An attribute's value as EMF writes it, so that saving the file doesn't change lines that nobody edited."""
    return '"' + str(value).replace("&", "&amp;").replace("<", "&lt;").replace('"', "&quot;") + '"'


class Writing:
    def __init__(self, out):
        self.out = out

    def element(self, indent, name, attributes, children=None):
        text = "".join(f' {key}={quoted(value)}' for key, value in attributes.items() if value is not None)
        self.out.write(f"{'  ' * indent}<{name}{text}")
        self.out.write("/>\n" if not children else ">\n")
        if children:
            children()
            self.out.write(f"{'  ' * indent}</{name}>\n")


def write(out, name, library):
    names = library["works"]

    def work(i):
        return f"//@{names[i][0]}.{names[i][1]}"

    out.write('<?xml version="1.0" encoding="UTF-8"?>\n')
    w = Writing(out)

    def contents():
        # What has its default value, the first literal of an enum, is left out, as EMF does.
        for book in library["books"]:
            w.element(1, "books", {"title": book["title"], "year": book.get("year"), "category": other_than(book["category"], "Fiction"),
                                   "referenceOnly": flag(book.get("referenceOnly")), "writer": f"//@writers.{book['writer']}",
                                   "pages": book.get("pages")})
        for recording in library["recordings"]:
            w.element(1, "recordings", {"title": recording["title"], "year": recording["year"],
                                        "category": other_than(recording["category"], "Fiction"),
                                        "writer": f"//@writers.{recording['writer']}", "minutes": recording["minutes"],
                                        "medium": other_than(recording["medium"], "Disc")})
        for writer in library["writers"]:
            w.element(1, "writers", {key: writer.get(key) for key in ("firstName", "lastName", "born", "died")})
        for each in library["readingLists"]:
            def items(works=each["works"]):
                for i in works:
                    w.element(2, names[i][0], {"href": f"#{work(i)}"})
            w.element(1, "readingLists", {"title": each["title"], "compiler": f"//@employees.{each['compiler']}"}, items if each["works"] else None)
        for employee in library["employees"]:
            manager = employee["manager"]
            w.element(1, "employees", {**{key: employee[key] for key in ("firstName", "lastName", "jobTitle", "hired")},
                                       "manager": None if manager is None else f"//@employees.{manager}"})
        for borrower in library["borrowers"]:
            w.element(1, "borrowers", {**{key: borrower.get(key) for key in ("firstName", "lastName", "cardNumber", "profession", "joined")},
                                       "blocked": flag(borrower["blocked"])})
        for b, branch in enumerate(library["branches"]):
            def branch_contents(branch=branch, b=b):
                for copy in branch["copies"]:
                    w.element(2, "copies", {"barcode": copy["barcode"], "work": work(copy["work"]),
                                            "condition": other_than(copy["condition"], "Good")})
                for loan in branch["loans"]:
                    w.element(2, "loans", {"copy": f"//@branches.{b}/@copies.{loan['copy']}", "borrower": f"//@borrowers.{loan['borrower']}",
                                           "borrowed": loan["borrowed"], "due": loan["due"], "returned": loan["returned"]})
            w.element(1, "branches", {"name": branch["name"], "address": branch["address"], "manager": f"//@employees.{branch['manager']}",
                                      "staff": " ".join(f"//@employees.{i}" for i in branch["staff"]) or None},
                      branch_contents if branch["copies"] or branch["loans"] else None)

    w.element(0, "athenaeum:Library", {"xmi:version": "2.0", "xmlns:xmi": "http://www.omg.org/XMI",
                                       "xmlns:athenaeum": NAMESPACE % "", "name": name}, contents)


def other_than(value, default):
    return None if value == default else value


def flag(value):
    return "true" if value else None


def make(sizes):
    chance = Chance(sizes.seed)
    today = sizes.today
    if sizes.source:
        writers, books, borrowers = converted(sizes.source)
        sizes.borrowers = len(borrowers)
    else:
        writers = made_up_writers(chance, sizes.writers)
        books = made_up_books(chance, sizes.books, sizes.writers)
        borrowers = [{**somebody(chance), "profession": chance.pick(PROFESSION)} for _ in range(sizes.borrowers)]
    recordings = [{"title": title(chance), "writer": chance.below(len(writers)), "category": chance.pick(CATEGORIES),
                   "year": chance.between(1920, 2020), "minutes": chance.between(20, 900), "medium": chance.pick(MEDIA)}
                  for _ in range(sizes.recordings if writers else 0)]
    works = [("books", i) for i in range(len(books))] + [("recordings", i) for i in range(len(recordings))]
    reference = set(chance.some(len(books), len(books) // 100))
    for i in reference:
        books[i]["referenceOnly"] = True
    blocked = set(chance.some(len(borrowers), len(borrowers) // 50))
    for i, borrower in enumerate(borrowers):
        borrower.update(cardNumber=f"{20000001 + i}", joined=today - datetime.timedelta(days=chance.between(701, 6000)), blocked=i in blocked)
    staff = employees(chance, max(sizes.employees, sizes.branches + 1), sizes.branches, today)
    branches = circulation(chance, sizes, works, reference, blocked, today)
    for b, branch in enumerate(branches):
        name = BRANCHES[b % len(BRANCHES)] + ("" if b < len(BRANCHES) else f" {b // len(BRANCHES) + 1}")
        branch.update(name=name, address=f"{chance.between(1, 200)} {chance.pick(STREETS)}", manager=b + 1,
                      staff=[i for i, employee in enumerate(staff) if employee["manager"] == b + 1])
    lists = [{"title": f"{chance.pick(ADJECTIVE)} {chance.pick(NOUN)}s: {chance.between(5, 15)} to start with", "compiler": chance.below(len(staff)),
              # Books and recordings in turn, so that their one order matters.
              "works": [chance.below(len(books)) if n % 3 or not recordings else len(books) + chance.below(len(recordings))
                        for n in range(chance.between(4, 12))]}
             for _ in range(sizes.lists if books else 0)]
    for each in lists:
        each["works"] = list(dict.fromkeys(each["works"]))
        each["title"] = re.sub(r"\d+", str(len(each["works"])), each["title"])
    return {"works": works, "books": books, "recordings": recordings, "writers": writers, "readingLists": lists,
            "employees": staff, "borrowers": borrowers, "branches": branches}


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n")[0], epilog="Without options, the library is as large as Project Gutenberg's catalog.")
    parser.add_argument("out", help="the .athenaeum file to write")
    parser.add_argument("--from", dest="source", metavar="LIBRARY", help="a gutenberg.library of Cambium's, for the books, writers and borrowers")
    parser.add_argument("--name", help="what the library is called")
    parser.add_argument("--seed", type=int, default=1, help="another seed makes up another library (default: 1)")
    parser.add_argument("--today", type=datetime.date.fromisoformat, default=datetime.date(2026, 12, 1), metavar="YYYY-MM-DD",
                        help="the day the loans lead up to (default: 2026-12-01)")
    for option, default in (("books", BOOKS), ("writers", WRITERS), ("borrowers", BORROWERS), ("recordings", 300), ("employees", 60),
                            ("branches", 8), ("copies", 2000), ("loans", 1200), ("lists", 40)):
        parser.add_argument(f"--{option}", type=int, default=default, metavar="N", help=f"default: {default}")
    sizes = parser.parse_args()
    if min(sizes.books, sizes.writers, sizes.borrowers, sizes.recordings, sizes.employees, sizes.copies, sizes.loans, sizes.lists) < 0 or sizes.branches < 1:
        parser.error("a library has at least one branch, and no negative counts")
    if sizes.books > 0 and sizes.writers == 0 and not sizes.source:
        parser.error("books need writers")
    library = make(sizes)
    name = sizes.name or ("Project Gutenberg Library" if sizes.source else "Athenaeum")
    with open(sizes.out, "w", encoding="utf-8", newline="\n") as out:
        write(out, name, library)
    count = 1 + sum(len(library[kind]) for kind in ("books", "recordings", "writers", "readingLists", "employees", "borrowers", "branches")) \
        + sum(len(branch["copies"]) + len(branch["loans"]) for branch in library["branches"])
    print(f"{sizes.out}: {count} objects, {len(library['books'])} books and {len(library['writers'])} writers")


if __name__ == "__main__":
    main()
