"""전/후 측정 스크립트.  사용: python3 bench.py <상품 수> [느린 쿼리 제한(초)]

단계
  before   : 저장소 현재 상태 (PK 외 인덱스 없음, 기존 쿼리/호출 흐름)
  index    : 03_indexes.sql 만 적용 (쿼리·코드는 그대로)
  index+code : 인덱스 + 호출 흐름 수정 (N+1 제거, 중복 count 제거)
지표
  ms    : 클라이언트에서 잰 벽시계 시간(실행 + 전체 행 fetch). 반복 실행의 중앙값
  gets  : Oracle 'session logical reads' 증가량 = 읽은 블록 수(버퍼 캐시 기준, 실행 환경과 무관한 작업량)
  sql   : 한 요청이 DB 에 보낸 쿼리 수
"""
import hashlib, json, statistics, subprocess, sys, time
import oracledb
from queries import *

P = int(sys.argv[1])
LIMIT = int(sys.argv[2]) if len(sys.argv) > 2 else 3600
ST = "게시중"
DSN = dict(user="kream", password="kream", dsn="localhost/XEPDB1")

def sqlplus(script):
    r = subprocess.run(["docker", "exec", "-i", "ora", "bash", "-c",
                        "cd /tmp/bench && NLS_LANG=.AL32UTF8 sqlplus -s kream/kream@//localhost/XEPDB1"],
                       input=script, text=True, capture_output=True)
    if "ORA-" in r.stdout:
        print(r.stdout)
    return r.stdout

def q(cur, sql, **b):
    cur.execute(sql, b)
    return cur.fetchall()

# ---- 한 번의 API 요청이 DB 에 보내는 쿼리 흐름 --------------------------------
def kw_flow(kw, size, dedup):
    """ProductService.searchList: 페이지 조회 + Page 용 count + (기존) 별도 count 한 번 더."""
    def f(cur):
        rows = q(cur, KW_PAGE, st=ST, kw=kw, n=size); n = 1
        if len(rows) == size:          # Spring Data 는 첫 페이지가 꽉 찼을 때만 count 쿼리를 보낸다
            q(cur, KW_COUNT, st=ST, kw=kw); n += 1
        if not dedup:                  # 기존 코드: countAllBy... 를 추가로 호출
            q(cur, KW_COUNT, st=ST, kw=kw); n += 1
        return rows, n
    return f

def search_flow(sql, binds, n_plus_1):
    """ProductService.userList: 목록 쿼리 + (기존) 결과 행마다 최저가 쿼리."""
    def f(cur):
        rows = q(cur, sql, st=ST, **binds); n = 1
        if n_plus_1:
            for r in rows:
                q(cur, N1_MIN, id=r[0]); n += 1
        return rows, n
    return f

def popular_flow(cur):
    return q(cur, POPULAR, st=ST), 1

FILT = dict(cat="스니커즈", brand="Nike")
def flows(code_fixed):
    return {
        "키워드 검색 (흔한 단어 'nike')": kw_flow("%nike%", 10, code_fixed),
        "키워드 검색 (결과 없는 단어)": kw_flow("%zzz-없는상품%", 10, code_fixed),
        "필터 검색 (스니커즈+Nike)": search_flow(SEARCH_FILTERED, FILT, not code_fixed),
        "필터 검색 (조건 없음, SHOP 첫 화면)": search_flow(SEARCH_ALL, {}, not code_fixed),
        "인기 상품 TOP 12 (메인)": popular_flow,
    }

def gets(cur):
    cur.execute("select value from v$mystat m join v$statname n using (statistic#) where n.name = 'session logical reads'")
    return cur.fetchone()[0]

def measure(stage, code_fixed):
    out = {}
    for name, f in flows(code_fixed).items():
        conn = oracledb.connect(**DSN); conn.call_timeout = LIMIT * 1000
        cur = conn.cursor(); cur.arraysize = 1000
        times = []; rows = nsql = g = None
        try:
            f(cur)                                     # 워밍업(파싱·캐시 적재), 측정 제외... 단 느리면 이 실행을 측정값으로 쓴다
        except oracledb.Error as e:
            out[name] = dict(timeout=LIMIT, error=str(e)[:80]); print(stage, name, "TIMEOUT >", LIMIT, "s", flush=True)
            conn.close(); continue
        t0 = time.perf_counter(); g0 = gets(cur); base = gets(cur) - g0
        t0 = time.perf_counter(); g0 = gets(cur)
        data, nsql = f(cur); rows = len(data)
        digest = hashlib.sha1(repr(sorted(data, key=repr)).encode()).hexdigest()[:12]   # 전/후 결과 동일성 확인용
        first = time.perf_counter() - t0; g = gets(cur) - g0 - base
        times.append(first)
        reps = 10 if first < 1 else 4 if first < 20 else 2 if first < 120 else 0
        for _ in range(reps):
            t0 = time.perf_counter(); f(cur); times.append(time.perf_counter() - t0)
        out[name] = dict(ms=round(1000 * statistics.median(times), 2), min_ms=round(1000 * min(times), 2),
                         max_ms=round(1000 * max(times), 2), runs=len(times), rows=rows, sql=nsql, gets=g, digest=digest)
        print(stage, name, out[name], flush=True)
        conn.close()
    return out

def plans(tag):
    """실제 실행 통계가 포함된 실행계획(ALLSTATS LAST)을 파일로 저장."""
    conn = oracledb.connect(**DSN); conn.call_timeout = LIMIT * 1000
    cur = conn.cursor(); cur.arraysize = 1000
    cur.execute("alter session set statistics_level = all")
    txt = []
    for name, sql, b in [("키워드 검색 - 페이지", KW_PAGE, dict(st=ST, kw="%nike%", n=10)),
                         ("키워드 검색 - count", KW_COUNT, dict(st=ST, kw="%nike%")),
                         ("필터 검색 (스니커즈+Nike)", SEARCH_FILTERED, dict(st=ST, **FILT)),
                         ("최저가 단건 (N+1 쿼리)", N1_MIN, dict(id=1)),
                         ("인기 상품 TOP 12", POPULAR, dict(st=ST))]:
        try:
            q(cur, sql, **b)
            cur.execute("select prev_sql_id, prev_child_number from v$session where sid = sys_context('userenv','sid')")
            sid, child = cur.fetchone()
            cur.execute("select plan_table_output from table(dbms_xplan.display_cursor(:1, :2, 'ALLSTATS LAST'))", [sid, child])
            txt.append(f"##### {name}\n" + "\n".join(r[0] for r in cur.fetchall()))
        except oracledb.Error as e:
            txt.append(f"##### {name}\n(실행 실패: {str(e)[:80]})")
    open(f"results/plans_{P}_{tag}.txt", "w").write("\n\n".join(txt) + "\n")
    conn.close()

if __name__ == "__main__":
    import os; os.makedirs("results", exist_ok=True)
    subprocess.run("docker cp . ora:/tmp/bench", shell=True, check=True, capture_output=True)
    subprocess.run(["docker", "exec", "-i", "ora", "bash", "-c", "cd /tmp/bench && NLS_LANG=.AL32UTF8 sqlplus -s kream/kream@//localhost/XEPDB1"],
                   input="".join(f"drop table {t} cascade constraints purge;\n" for t in ["pro_size", "pro_img", "purchase", "sales", "transaction", "product"]),
                   text=True, capture_output=True)
    sqlplus(f"@01_schema.sql\n@02_data.sql {P}\n")
    res = {"products": P, "limit_s": LIMIT}
    c = oracledb.connect(**DSN); cur = c.cursor()
    res["tables"] = dict(q(cur, "select lower(table_name), num_rows from user_tables"))
    res["before"] = measure("before", False)
    if P <= 10000: plans("before")
    sqlplus("@03_indexes.sql\nexec dbms_stats.gather_schema_stats(user)\n")
    res["indexes_mb"] = dict(q(cur, "select lower(segment_name), round(bytes/1048576, 1) from user_segments where segment_type = 'INDEX' and segment_name like 'IX_%'"))
    res["index"] = measure("index", False)
    res["index+code"] = measure("index+code", True)
    plans("after")
    json.dump(res, open(f"results/result_{P}.json", "w"), ensure_ascii=False, indent=1)
