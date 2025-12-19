# benchmark_distributed_matrix.py
import multiprocessing as mp
import time
import csv
import os

from distributed_matrix_lib import (
    initialize_matrix,
    naive_matmul,
    block_multiply,
    matrices_equal,
    worker_block_task,
    compose_from_blocks,
)


def run_experiments():
    sizes = [32, 64, 128, 256, 512, 1024, 2048]
    block_size = 32
    num_procs = mp.cpu_count()

    csv_path = "results_python_multiprocessing.csv"
    with open(csv_path, "w", newline="") as f:
        writer = csv.writer(f)
        writer.writerow([
            "N", "blockSize", "processes",
            "naiveMs", "blockedMs", "distributedMs",
            "equalNaiveBlocked", "equalNaiveDistributed"
        ])

        for n in sizes:
            if n % block_size != 0:
                print(f"Saltando N={n} porque no es múltiplo de block_size={block_size}")
                continue

            print(f"==== N = {n} ====")
            A = initialize_matrix(n)
            B = initialize_matrix(n)

            # Naive local
            t0 = time.time()
            C_naive = naive_matmul(A, B, n)
            t1 = time.time()
            naive_ms = (t1 - t0) * 1000.0
            print(f"Naive local: {naive_ms:.1f} ms")

            # Blocked local
            t0 = time.time()
            C_blocked = block_multiply(A, B, n, block_size)
            t1 = time.time()
            blocked_ms = (t1 - t0) * 1000.0
            print(f"Blocked local: {blocked_ms:.1f} ms")

            # Distribuida con multiprocessing
            num_blocks = n // block_size
            tasks = [
                (br, bc, num_blocks, block_size, A, B)
                for br in range(num_blocks)
                for bc in range(num_blocks)
            ]

            t0 = time.time()
            with mp.Pool(processes=num_procs) as pool:
                results = pool.map(worker_block_task, tasks)

            blocks = {}
            for br, bc, c_block in results:
                blocks[(br, bc)] = c_block

            C_dist = compose_from_blocks(blocks, n, block_size)
            t1 = time.time()
            dist_ms = (t1 - t0) * 1000.0
            print(f"Distributed (multiprocessing): {dist_ms:.1f} ms")

            eq_nb = matrices_equal(C_naive, C_blocked)
            eq_nd = matrices_equal(C_naive, C_dist)
            print(f"Naive vs Blocked iguales?: {eq_nb}")
            print(f"Naive vs Distributed iguales?: {eq_nd}\n")

            writer.writerow([
                n, block_size, num_procs,
                f"{naive_ms:.3f}", f"{blocked_ms:.3f}", f"{dist_ms:.3f}",
                eq_nb, eq_nd
            ])

    print(f"Resultados guardados en {os.path.abspath(csv_path)}")


if __name__ == "__main__":
    run_experiments()
