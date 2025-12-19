# distributed_matrix_lib.py
import random
from typing import List, Tuple, Dict


def initialize_matrix(n: int) -> List[List[float]]:
    return [[random.random() * 10.0 for _ in range(n)] for _ in range(n)]


def naive_matmul(A, B, n: int):
    C = [[0.0] * n for _ in range(n)]
    for i in range(n):
        for j in range(n):
            s = 0.0
            for k in range(n):
                s += A[i][k] * B[k][j]
            C[i][j] = s
    return C


def block_multiply(A, B, n: int, block_size: int):
    C = [[0.0] * n for _ in range(n)]
    for i0 in range(0, n, block_size):
        for j0 in range(0, n, block_size):
            for k0 in range(0, n, block_size):
                for i in range(i0, min(i0 + block_size, n)):
                    for j in range(j0, min(j0 + block_size, n)):
                        s = 0.0
                        for k in range(k0, min(k0 + block_size, n)):
                            s += A[i][k] * B[k][j]
                        C[i][j] += s
    return C


def matrices_equal(C1, C2, eps: float = 1e-6) -> bool:
    if len(C1) != len(C2) or len(C1[0]) != len(C2[0]):
        return False
    n = len(C1)
    for i in range(n):
        for j in range(n):
            if abs(C1[i][j] - C2[i][j]) > eps:
                return False
    return True


def worker_block_task(args) -> Tuple[int, int, List[List[float]]]:
    """
    Calcula un bloque C(br, bc) usando A y B completas.
    Recibe (br, bc, num_blocks, block_size, A, B).
    """
    br, bc, num_blocks, block_size, A, B = args
    n = num_blocks * block_size
    c_block = [[0.0] * block_size for _ in range(block_size)]

    for k_block in range(num_blocks):
        row_start = br * block_size
        col_start = bc * block_size
        a_col_start = k_block * block_size
        b_row_start = k_block * block_size

        for i in range(block_size):
            ai = row_start + i
            if ai >= n:
                break
            for j in range(block_size):
                bj = col_start + j
                if bj >= n:
                    break
                s = 0.0
                for k in range(block_size):
                    ak = a_col_start + k
                    bk = b_row_start + k
                    if ak >= n or bk >= n:
                        break
                    s += A[ai][ak] * B[bk][bj]
                c_block[i][j] += s

    return br, bc, c_block


def compose_from_blocks(blocks: Dict[Tuple[int, int], List[List[float]]],
                        n: int, block_size: int):
    C = [[0.0] * n for _ in range(n)]
    num_blocks = n // block_size
    for br in range(num_blocks):
        for bc in range(num_blocks):
            c_block = blocks[(br, bc)]
            row_start = br * block_size
            col_start = bc * block_size
            for i in range(block_size):
                ai = row_start + i
                if ai >= n:
                    break
                for j in range(block_size):
                    bj = col_start + j
                    if bj >= n:
                        break
                    C[ai][bj] = c_block[i][j]
    return C
