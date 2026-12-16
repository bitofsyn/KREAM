"""results/result_*.json 을 읽어 비교표(마크다운)를 출력한다.  사용: python3 report.py"""
import glob, json

def fmt_ms(v):
    return f"{v/1000:,.2f} s" if v >= 1000 else f"{v:,.1f} ms"

for path in sorted(glob.glob("results/result_*.json"), key=lambda p: int(p.split("_")[-1][:-5])):
    d = json.load(open(path)); t = d["tables"]
    print(f"\n### 상품 {d['products']:,}건 (거래 {t['transaction']:,} · 판매입찰 {t['sales']:,} · 구매입찰 {t['purchase']:,} · 이미지 {t['pro_img']:,} · 사이즈 {t['pro_size']:,})\n")
    print("| 시나리오 | 단계 | 응답시간(중앙값) | 읽은 블록 수 | 쿼리 수 | 결과 행 | 시간 감소 |")
    print("|---|---|---:|---:|---:|---:|---:|")
    for name, b in d["before"].items():
        for stage, label in (("before", "개선 전"), ("index", "인덱스만"), ("index+code", "인덱스+코드")):
            r = d[stage][name]
            if "timeout" in r:
                print(f"| {name} | {label} | **{r['timeout']}초 초과(중단)** | - | - | - | - |"); continue
            if stage == "before" or "timeout" in b:
                gain = "-" if stage == "before" else f"{b['timeout']*1000/r['ms']:,.0f}배 이상"
            else:
                same = "" if r["digest"] == b["digest"] else " ⚠결과 다름"
                gain = f"{b['ms']/r['ms']:,.1f}배 ({100*(1-r['ms']/b['ms']):.1f}%↓){same}"
            print(f"| {name} | {label} | {fmt_ms(r['ms'])} | {r['gets']:,} | {r['sql']:,} | {r['rows']:,} | {gain} |")
