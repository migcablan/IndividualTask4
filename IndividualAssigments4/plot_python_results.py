import csv
import matplotlib.pyplot as plt


JAVA_STYLE = dict(marker='o')
PY_STYLE = dict(marker='s')


def read_python_csv(path="results_python_multiprocessing.csv"):
    Ns = []
    naive = []
    blocked = []
    dist = []
    with open(path, newline="") as f:
        reader = csv.DictReader(f)
        for row in reader:
            Ns.append(int(row["N"]))
            naive.append(float(row["naiveMs"]))
            blocked.append(float(row["blockedMs"]))
            dist.append(float(row["distributedMs"]))
    return Ns, naive, blocked, dist


def plot_times(Ns, naive, blocked, dist, out_file="python_times_vs_N.png"):
    plt.figure(figsize=(8, 5))
    plt.plot(Ns, naive, label="Naive", **JAVA_STYLE)
    plt.plot(Ns, blocked, label="Blocked", **PY_STYLE)
    plt.plot(Ns, dist, label="Distributed", marker='^')

    plt.xscale("log")   # corregido: sin basex
    plt.yscale("log")
    plt.xlabel("N (tamaño de la matriz)")
    plt.ylabel("Tiempo (ms)")
    plt.title("Python: tiempo vs tamaño de matriz")
    plt.legend()
    plt.grid(True, which="both", ls="--", alpha=0.4)
    plt.tight_layout()
    plt.savefig(out_file, dpi=200)
    plt.close()


def plot_speedup(Ns, naive, dist, out_file="python_speedup_distributed.png"):
    speedup = [n / d if d > 0 else 0.0 for n, d in zip(naive, dist)]

    plt.figure(figsize=(8, 5))
    plt.plot(Ns, speedup, marker='o')
    plt.xscale("log")   # corregido: sin basex
    plt.xlabel("N (tamaño de la matriz)")
    plt.ylabel("Speedup (naive / distributed)")
    plt.title("Python: speedup distribuido vs tamaño")
    plt.grid(True, which="both", ls="--", alpha=0.4)
    plt.tight_layout()
    plt.savefig(out_file, dpi=200)
    plt.close()


def plot_bars_2048(Ns, naive, blocked, dist, out_file="python_n2048_bars.png"):
    if 2048 not in Ns:
        return
    idx = Ns.index(2048)
    vals = [naive[idx], blocked[idx], dist[idx]]
    labels = ["Naive", "Blocked", "Distributed"]

    plt.figure(figsize=(6, 4))
    plt.bar(labels, vals)
    plt.yscale("log")
    plt.ylabel("Tiempo (ms)")
    plt.title("Python: tiempos para N=2048")
    plt.tight_layout()
    plt.savefig(out_file, dpi=200)
    plt.close()


def main():
    Ns, naive, blocked, dist = read_python_csv()
    plot_times(Ns, naive, blocked, dist)
    plot_speedup(Ns, naive, dist)
    plot_bars_2048(Ns, naive, blocked, dist)


if __name__ == "__main__":
    main()
