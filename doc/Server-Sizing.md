# Server sizing

This document describes how many resources an Adina server needs, based on
performance tests, and how to check a configuration on a running server. The
parameters mentioned here are described in the
[.env.example](../deploy/.env.example).

## What needs resources

Imports, updates, and network calculations run as background tasks. At most
`APP_TASKS_MAX_PARALLEL` of them run at the same time; further tasks wait in a
queue, and a user can have only one waiting or running task. The memory and
CPU that a server needs therefore mainly depend on the number of parallel
tasks, not on the number of users:

* **Memory:** the Java heap gets 85% of `APP_MEMORY_LIMIT`. It needs a base of
  about 300 MB, plus the memory of each running task.
* **CPU:** each running task uses about `APP_CALCULATION_THREADS` cores.
* **Disk:** the database grows with the buildings, streets, and network
  solutions of all projects.

## Measurements

The measurements were done on a machine with 8 cores and a heap of 2.1 GB
(`APP_MEMORY_LIMIT=2560m`), with the test projects of the development database
(500 to 6,400 buildings). The memory values are the peaks of the used heap.

**Network calculations.** The time and memory grow with the number of
connected buildings. In a project with 6,400 buildings:

| Connected buildings | Time, 4 threads | Time, 1 thread | Peak heap |
|--------------------:|----------------:|---------------:|----------:|
|                  50 |           1.0 s |          1.6 s |    220 MB |
|                 100 |           0.9 s |          1.6 s |    220 MB |
|                 250 |           1.3 s |          2.1 s |    220 MB |
|                 500 |           3.0 s |          3.8 s |    330 MB |
|               1,000 |          15.7 s |         17.5 s |    700 MB |

More threads per calculation help little. When several calculations run in
parallel, the threads compete for the cores (4 threads each, i.e.
`APP_CALCULATION_THREADS=0` on 8 cores):

| Parallel calculations | Average time | Maximum time | Peak heap |
|----------------------:|-------------:|-------------:|----------:|
|                     1 |        0.3 s |        0.7 s |    360 MB |
|                     2 |        0.4 s |        1.0 s |    530 MB |
|                     3 |        0.5 s |        1.7 s |    680 MB |
|                     4 |        0.6 s |        1.8 s |    860 MB |
|                     7 |        1.4 s |        4.3 s |  1,170 MB |

**CityGML imports.** Reading and processing the CityGML files, without
storing the buildings in the database and without fetching the streets from
OpenStreetMap; the test files contained about 80 buildings per MB:

| File size | Buildings | Time  | Peak heap | Heap after GC |
|----------:|----------:|------:|----------:|--------------:|
|     20 MB |     1,600 | 1.4 s |    185 MB |         50 MB |
|     50 MB |     4,000 | 2.0 s |    220 MB |        115 MB |
|    100 MB |     8,000 | 3.2 s |    425 MB |        205 MB |

**Database.** A building needs about 0.7 KB in the database, including its
share of the streets and indexes. A network solution needs 0.2 to 0.7 MB,
mostly for the image of the pipe plan.

## Estimate

From these measurements, the following estimate was derived for different
numbers of users. It assumes 50% starter, 25% advanced, and 25% professional
users with the default limits, 2 projects per user, and parallel tasks for
50% of the active users:

| Users | Active users | `APP_TASKS_MAX_PARALLEL` | `APP_MEMORY_LIMIT` | Server RAM | vCPU | Disk  |
|------:|-------------:|-------------------------:|-------------------:|-----------:|-----:|------:|
|    10 |            2 |                        1 |              1024m |       4 GB |    2 | 10 GB |
|    50 |            3 |                        2 |              1280m |       4 GB |  2–3 | 10 GB |
|   100 |            5 |                        3 |              1600m |       4 GB |    4 | 15 GB |
|   500 |            8 |                        4 |              2048m |       8 GB |  4–6 | 20 GB |
| 1,000 |           13 |                        7 |              3200m |       8 GB |    8 | 40 GB |

How the values were derived:

* **`APP_MEMORY_LIMIT`:** 300 MB base plus 350 MB per parallel task (a
  calculation with 500 connected buildings or an import of 100 MB), divided by
  0.85 for the heap share.
* **Server RAM:** `APP_MEMORY_LIMIT`, plus 0.75 to 1.5 GB for PostgreSQL and
  about 1 GB for the operating system and Docker, rounded up to a common
  server size. The database container has a fixed limit of 768 MB in the
  [docker-compose.yaml](../deploy/docker-compose.yaml), which may be raised
  for larger installations.
* **vCPU:** one core per parallel task with one thread per calculation (the
  default), plus one for the database and the operating system.
* **Disk:** with the upload limits, a project has up to about 1,600, 4,000, or
  8,000 buildings. With 2 projects per user, this is on average about 9 MB per
  user. On top of this, about 5 GB are needed for the Docker images, the
  write-ahead log of PostgreSQL, and logs, plus a reserve for backups.

With these settings, a task of a user with the default limits runs at most
about 4 seconds; when it waits in the queue for another task, the user waits
up to about 10 seconds.

## Recommendations

* Keep `APP_CALCULATION_THREADS=1` (the default). This uses the cores for
  parallel tasks instead of a few slightly faster calculations, and the CPU
  load is easier to plan. More threads only make sense for a server with many
  cores and few parallel tasks.
* Admins have no limits. A calculation with 1,000 connected buildings already
  takes about 16 seconds and 700 MB; much larger calculations can exceed the
  memory of a small configuration.
* The estimate is a starting point. The test files for the import contained
  copies of a single building, and real files can contain more or fewer
  buildings per MB. Storing the buildings in the database, fetching the
  streets from OpenStreetMap, Excel imports, and the upload itself were not
  measured. Check the configuration on the target server, as described below.

## Checking a configuration

The server logs a line for each finished task with its waiting and running
time:

```
Finished CALCULATION task 6e8a…: ok; waited 0 ms, ran 5312 ms
```

To check a configuration, run representative projects one after another and
in parallel, and compare these times with the CPU and memory usage. In the
`deploy` folder:

```bash
docker compose logs app | grep "Finished .* task"
docker stats
```

With the log level `DEBUG` for the tasks (see the `.env.example`), the server
also logs the number of running and waiting tasks and the used memory after
each task.
