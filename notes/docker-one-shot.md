# Docker One Shot: Session Notes

**Source:** *Docker Tutorial for beginners - Complete One Shot* (YouTube, ~2h 06m)
**How to use this:** skim §1 and §14 for a refresh; open the rest when you need detail. `[mm]` is the minute in the video.

**Legend**
- Unmarked text: taught in the video.
- **⚠️ Correction**: the video says something inaccurate; this is the accurate version.
- **➕ Extra**: not in the video, added because it matters in practice.

Commands and files are reconstructed from an auto-generated Hindi transcript, so spellings follow the official image docs rather than the on-screen text.

## Contents

1. [Mental model](#1-mental-model)
2. [Why Docker exists](#2-why-docker-exists)
3. [Images vs containers](#3-images-vs-containers)
4. [Container lifecycle](#4-container-lifecycle)
5. [Tags and layers](#5-tags-and-layers)
6. [Port binding](#6-port-binding)
7. [Troubleshooting](#7-troubleshooting)
8. [Docker vs virtual machines](#8-docker-vs-virtual-machines)
9. [Project: Node app + MongoDB](#9-project-node-app--mongodb)
10. [Docker Compose](#10-docker-compose)
11. [Dockerfile and publishing](#11-dockerfile-and-publishing)
12. [Volumes](#12-volumes)
13. [Networking](#13-networking)
14. [Command cheat sheet](#14-command-cheat-sheet)
15. [Corrections at a glance](#15-corrections-at-a-glance)
16. [Self-test](#16-self-test)

---

## 1. Mental model

```
Dockerfile --build--> Image --run--> Container
                       |  ^
                  push |  | pull
                       v  |
                     Registry (Docker Hub)
```

- **Dockerfile**: the recipe.
- **Image**: read-only, layered template. The thing you share.
- **Container**: a running (or stopped) instance of an image, with its own filesystem, ports and environment.
- **Volume**: storage that outlives the container.
- **Network**: how containers find and talk to each other.
- **Compose**: one YAML file describing many containers.

## 2. Why Docker exists

`[01–04]` The problem is **"it works on my machine"**. One developer has Node 16 + MongoDB 4.2; a new joiner installs Node 20 + MongoDB 6. What goes wrong:

- Installing dependencies one by one by hand is error-prone.
- Code may depend on a specific version of a dependency.
- Commands that work on one OS may not work on another.
- The same drift happens again on the production server.

Docker packages the app **and** its dependencies into one unit that is shared and deployed as is.

`[06–08]` What containers give you:

| Property | Meaning |
|---|---|
| Portable | The same unit runs on any teammate's machine or server |
| Lightweight | Little overhead; cheap to create, update, delete and run many of |
| Isolated | App A on Node 16 and app B on Node 20, side by side on one host |

**➕ Extra:** portability has limits. A container needs a compatible **kernel** and **CPU architecture**. An `amd64`-only image on an Apple Silicon Mac runs under emulation, or not at all.

## 3. Images vs containers

`[09–11]` An image is to a container what a **class** is to an **object**.

| | Image | Container |
|---|---|---|
| Nature | Static snapshot / blueprint | Running instance |
| Mutable | No | Yes, through its own writable layer |
| Uses CPU/RAM | No, only disk | Yes |
| What you share | This | Never directly |
| Cardinality | One | Many per image |

**⚠️ Correction:** the video calls an image an "executable file". It is really a stack of read-only filesystem layers plus metadata (default command, env, exposed ports). It also says images are generally tiny. `hello-world` is a few KB, but images such as `mysql` or `node` run to hundreds of MB.

## 4. Container lifecycle

`[14–19]` **Setup:** install Docker Desktop from docker.com, then verify with `docker -v`. Docker Hub (hub.docker.com) is to images what GitHub is to code.

`[23]` **What `docker run hello-world` does:**
1. The Docker client contacts the Docker **daemon**, the process that does the real work.
2. The daemon pulls the image from Docker Hub if it is not available locally.
3. The daemon creates a new container from the image and runs it.
4. The output is streamed back to your terminal.

### pull vs run vs start

This is the distinction most worth remembering `[24, 27]`:

| Command | Effect |
|---|---|
| `docker pull IMAGE` | Downloads the image only |
| `docker run IMAGE` | Pulls if missing, then **always creates a new container** and starts it |
| `docker start CONTAINER` | Restarts an **existing** stopped container |

### Key `run` options

| Flag | Purpose | At |
|---|---|---|
| `-it` | Interactive terminal inside the container | `[25]` |
| `-d` | Detached (background); the default is attached | `[32]` |
| `-e KEY=VALUE` | Environment variable | `[32]` |
| `--name NAME` | Custom name instead of a random one | `[33]` |
| `-p HOST:CONTAINER` | Port binding | `[39]` |
| `--network NAME` | Join a network | `[55]` |
| `-v SOURCE:TARGET` | Attach storage | `[103]` |

```bash
docker run -it ubuntu
```

```bash
docker run -d -e MYSQL_ROOT_PASSWORD=secret --name mysql-older mysql:8.0
```

MySQL requires a root password setting, otherwise the container exits. Each image's Docker Hub page lists its required variables.

### Listing and removing

- `docker ps` shows running containers; `docker ps -a` shows all of them.
- `docker rm` removes a **container**; `docker rmi` removes an **image**.
- `[28]` `rmi` fails with "image is being used by stopped container" until you `rm` that container. A stopped container still references its image.

**➕ Extra:** a container lives exactly as long as its main process (PID 1). That is why leaving the shell of `docker run -it ubuntu` stops the container: the shell **is** PID 1.

## 5. Tags and layers

`[21, 29]` A **tag** is a version or variant of an image: `mysql:8.0`, `node:20`. With no tag, Docker uses `latest`.

**➕ Extra:** `latest` is only the default tag name. It is not guaranteed to be the newest, and it moves over time. Pin a specific version in anything you deploy.

`[30, 34–36]` An image is a stack of layers:

```
+-----------------------------+
| Container layer (writable)  |  one per container
+-----------------------------+
| App layers     (read-only)  |
| Node layers    (read-only)  |
| Debian base    (read-only)  |
+-----------------------------+
```

- Image layers are **immutable**. Only the container layer on top is writable.
- Layers are **shared**. Pulling `mysql:latest` after `mysql:8.0` prints `Already exists` for common layers and downloads only the rest.
- `[88]` Images build on images: your app → `node` → `debian:bookworm-slim`.

**➕ Extra:** writes use **copy-on-write**. Changing a file from a lower layer first copies the whole file into the container layer. This is one reason databases belong on volumes, not in the container layer.

## 6. Port binding

`[37–42]` Container ports are separate from host ports. Two MySQL containers can both use 3306 internally without conflict, because each has its own network namespace. To reach one from the host, bind a host port to it:

```bash
docker run -d -e MYSQL_ROOT_PASSWORD=secret --name mysql-latest -p 8080:3306 mysql
```

```bash
docker run -d -e MYSQL_ROOT_PASSWORD=secret --name mysql-older -p 5000:3306 mysql:8.0
```

- The order is **`HOST:CONTAINER`**.
- A host port can be bound only once. Reusing it fails with `port is already allocated`.
- Container ports can repeat; host ports cannot.

**➕ Extra:** `-p 8080:3306` listens on all host interfaces, so other machines on your network may reach it. For local databases use `-p 127.0.0.1:3306:3306`.

## 7. Troubleshooting

`[42–45]`

| Need | Command |
|---|---|
| See what the container printed | `docker logs CONTAINER` |
| Open a shell in a running container | `docker exec -it CONTAINER /bin/bash` |
| Same, when the image has no bash | `docker exec -it CONTAINER /bin/sh` |
| Check environment variables, once inside | `env` |

Leaving an `exec` shell does **not** stop the container, because that shell is an extra process and not PID 1.

**➕ Extra:** `docker logs -f` follows live output, `docker inspect` dumps full config (IP, mounts, env, exit code), and `docker stats` shows live CPU and memory. For a container that exits immediately, start with `docker ps -a` for the exit code, then `docker logs`.

## 8. Docker vs virtual machines

`[45–48]` An OS has a kernel layer and an application layer above it. The video's framing: Docker virtualizes only the application layer, while a VM virtualizes both.

| | Docker | VM |
|---|---|---|
| Kernel | Shares the host's | Brings its own |
| Size | Usually MBs | Usually GBs |
| Startup | Near-instant | Boots a full OS |
| Isolation | Weaker (shared kernel) | Stronger |
| Guest OS | Needs a compatible kernel | Any |

Docker was built for Linux. On Mac and Windows, **Docker Desktop** bridges the gap.

**➕ Extra:**
- Containers are ordinary Linux processes. **Namespaces** isolate what they see (PIDs, network, mounts); **cgroups** limit what they use (CPU, memory).
- Docker Desktop bridges the gap by running a lightweight **Linux VM**. That explains slower bind mounts on Mac and why volume files are not visible in the Mac filesystem.
- Because the kernel is shared, a kernel exploit can cross container boundaries. Untrusted multi-tenant workloads usually get VM-level isolation (e.g. Firecracker).

## 9. Project: Node app + MongoDB

`[48–67]` A Node/Express app (`testapp`) runs **on the host** at port 5050 with `GET /getUsers` and `POST /addUser`. MongoDB is not installed locally; it runs in a container. Mongo Express provides a browser UI.

```
Host                              Docker network: mongo-network
+-------------------+            +------------------------------------+
| server.js :5050   |--:27017--> | mongo :27017                       |
|                   |            |    ^                               |
| Browser           |--:8081---> | mongo-express :8081 --mongo:27017--+
+-------------------+            +------------------------------------+
```

**Step 1: create a network** `[53]`

```bash
docker network create mongo-network
```

**Step 2: run MongoDB** `[54–57]`

```bash
docker run -d \
  -p 27017:27017 \
  --name mongo \
  --network mongo-network \
  -e MONGO_INITDB_ROOT_USERNAME=admin \
  -e MONGO_INITDB_ROOT_PASSWORD=qwerty \
  mongo
```

**Step 3: run Mongo Express** `[58–61]`

```bash
docker run -d \
  -p 8081:8081 \
  --name mongo-express \
  --network mongo-network \
  -e ME_CONFIG_MONGODB_ADMINUSERNAME=admin \
  -e ME_CONFIG_MONGODB_ADMINPASSWORD=qwerty \
  -e ME_CONFIG_MONGODB_URL="mongodb://admin:qwerty@mongo:27017" \
  mongo-express
```

- In the URL, `mongo` is the **container name**, which acts as the hostname.
- The UI at `localhost:8081` has its own login: **`admin` / `pass`**, not the database credentials.

**Step 4: verify** `[62–67]` Create the database and a `users` collection in the UI, add a document, then open `localhost:5050/getUsers`.

**Takeaway:** you can use any technology that has an image without installing it, whatever language your app is written in.

**⚠️ Correction:** the video says containers on the same network talk "without any port". They still use the **container port** (`mongo:27017`). What they do not need is a **published host port** (`-p`). Here `-p 27017:27017` exists only because `server.js` runs on the host.

## 10. Docker Compose

`[67–80]` Long `docker run` commands are hard to edit and repeat. Compose puts the same configuration in one YAML file.

`mongodb.yaml`:

```yaml
services:
  mongo:
    image: mongo
    ports:
      - "27017:27017"
    environment:
      MONGO_INITDB_ROOT_USERNAME: admin
      MONGO_INITDB_ROOT_PASSWORD: qwerty

  mongo-express:
    image: mongo-express
    ports:
      - "8081:8081"
    environment:
      ME_CONFIG_MONGODB_ADMINUSERNAME: admin
      ME_CONFIG_MONGODB_ADMINPASSWORD: qwerty
      ME_CONFIG_MONGODB_URL: mongodb://admin:qwerty@mongo:27017/
```

| `docker run` | Compose |
|---|---|
| `--name mongo` | service name `mongo` |
| image argument | `image:` |
| `-p` | `ports:` |
| `-e` | `environment:` |
| `-v` | `volumes:` |
| `--network` | automatic default network |

```bash
docker compose -f mongodb.yaml up -d
```

```bash
docker compose -f mongodb.yaml down
```

- `up` creates and starts everything. `down` removes the containers **and** the network; images stay.
- `[76]` Compose creates a default network (`testapp_default`) and puts every service on it.
- `[70, 77]` The top-level `version:` key is obsolete and triggers a warning, so it is left out above.
- `[76]` Remove older containers holding the same host ports first, or `up` fails.

**⚠️ Correction:** the video says to indent with a tab. YAML **forbids tab characters**; use spaces (2 by convention).

**➕ Extra:**
- Service names become DNS hostnames, which is why `mongo:27017` still works.
- `down` keeps named volumes. `down -v` deletes them, **including your data**.
- `depends_on` controls start order, not readiness. Add a `healthcheck` with `condition: service_healthy` if the app needs a ready database.
- A file named `compose.yaml` is found automatically, so `-f` is not needed.

## 11. Dockerfile and publishing

`[80–94]` **Dockerizing** means turning your app into an image. In real teams a CI/CD tool such as Jenkins does this and pushes the image to a public or private registry.

| Instruction | Purpose |
|---|---|
| `FROM` | Base image, e.g. `node` for a Node app |
| `WORKDIR` | Directory for the instructions that follow |
| `COPY` | Copy files from the host into the image |
| `RUN` | Execute a command at **build** time; many allowed |
| `CMD` | Default command at container **start**; only the last one counts |
| `ENV` | Set environment variables |
| `EXPOSE` | Declare the port the app listens on |

### Version from the video

The file is named exactly `Dockerfile`, with no extension:

```dockerfile
FROM node

ENV MONGO_DB_USERNAME=admin \
    MONGO_DB_PWD=qwerty

RUN mkdir -p testapp

COPY . /testapp

CMD ["node", "/testapp/server.js"]
```

`CMD` needs the full path because the container starts in `/`, not in `/testapp`.

### Build and run

```bash
docker build -t testapp:1.0 .
```

```bash
docker run testapp:1.0
```

`-t` sets `name:tag`. The `.` is the **build context**: the folder sent to the builder, where the Dockerfile is also looked up.

**⚠️ Correction:** `ENV` bakes credentials into the image. Anyone who pulls it can read them with `docker inspect` or `docker history`, and this image is then pushed to Docker Hub. Pass secrets at runtime with `-e`, `--env-file` or a secrets manager.

### ➕ Better version

```dockerfile
FROM node:20-slim

WORKDIR /testapp

COPY package*.json ./
RUN npm ci --omit=dev

COPY . .

USER node
EXPOSE 5050
CMD ["node", "server.js"]
```

`.dockerignore`:

```
node_modules
.git
.env
Dockerfile
*.yaml
```

- **Layer caching:** a changed layer invalidates every layer after it. Copying `package*.json` first means source edits do not reinstall dependencies.
- **`node_modules`** is installed inside the image, not copied. Native modules compiled on a Mac break on Linux. The video mentions this option at `[93–94]`.
- **`EXPOSE` is documentation only.** You still need `-p` to reach the app.
- **`USER node`** avoids running as root.

### Exercise from the video: all three in Compose

`[94]` The video suggests running the app, Mongo and Mongo Express together. Two things to watch:

- Inside a container, `localhost` means **that container**. The app's Mongo URL must change from `localhost:27017` to `mongo:27017`.
- The app needs `ports: - "5050:5050"` to be reachable from your browser.

### Publish to Docker Hub

`[95–99]`
1. Create a repository on Docker Hub, public or private.
2. Build the image with the exact name `USERNAME/REPO`.
3. Log in, then push.

```bash
docker build -t USERNAME/testapp:1.0 .
```

```bash
docker login
```

```bash
docker push USERNAME/testapp:1.0
```

With no tag, the image is pushed as `latest`. `docker login` uses either a username and password or a one-time browser code. Teammates then just run `docker pull USERNAME/testapp:1.0`.

**➕ Extra:** `docker tag testapp:1.0 USERNAME/testapp:1.0` renames an existing image without rebuilding it.

## 12. Volumes

`[99–119]` A volume is persistent storage outside the container's own filesystem, mounted at a path inside it. It survives deletion of the container.

**⚠️ Correction (the biggest one in the video):** it says several times `[78, 100, 106]` that data is lost when a container is **stopped or restarted**. That is wrong. The writable layer survives `stop`, `start` and `restart`. It is lost when the container is **removed** (`docker rm`, `compose down`). In the demo, the old data was missing because the containers had been **deleted and recreated**.

| Action | Container layer | Volume |
|---|---|---|
| `stop` / `start` / `restart` | Kept | Kept |
| `rm`, `compose down` | **Lost** | Kept (named volumes and bind mounts) |
| `compose down -v` | **Lost** | **Lost** (bind mounts are kept) |

### Three ways to attach storage

| Type | Syntax | Managed by | Use for |
|---|---|---|---|
| Named volume | `-v myvolume:/data/db` | Docker | Databases, production; the usual default |
| Anonymous volume | `-v /data/db` | Docker, random name | Temporary data |
| Bind mount | `-v /abs/host/path:/data/db` | You / host OS | Live-editing source, sharing host files |

### Bind mount demo

`[102–108]`

```bash
docker run -it -v ~/Desktop/data:/test/data ubuntu
```

Files created in `/test/data` appear in `~/Desktop/data`, and remain there after the container is deleted.

### With Compose

`[108–112]` The video adds a bind mount to the Mongo service. MongoDB stores its data in `/data/db`:

```yaml
services:
  mongo:
    volumes:
      - /Users/YOUR_USER/Desktop/data:/data/db
```

After `down` and `up`, the old database is still there.

**➕ Extra:** the named volume version, preferable for a database:

```yaml
services:
  mongo:
    image: mongo
    volumes:
      - mongo-data:/data/db

volumes:
  mongo-data:
```

### Commands and `--mount`

`[113–119]` Manage volumes with `docker volume ls`, `create`, `rm` and `prune`. `--mount` does the same job as `-v` with explicit keys:

```bash
docker run -d --mount type=volume,source=myvolume,target=/data/db mongo
```

`docker volume prune` deletes unused **anonymous** volumes only. Add `-a` to include unused named ones.

Volumes are stored under `/var/lib/docker/volumes` on Linux. On a Mac that path is inside Docker Desktop's VM.

**➕ Gotchas**
- **Do not share one volume between two database servers.** The video illustrates volume sharing with two Mongo containers `[102]`. Sharing works for ordinary files, but two `mongod` processes cannot use the same data directory.
- **`MONGO_INITDB_ROOT_*` applies only when the data directory is empty.** Changing the password in YAML later has no effect on an existing volume.
- **A typo in a `-v` host path** silently creates an empty directory. `--mount type=bind` reports an error instead.

## 13. Networking

`[52–53, 119–124]` Docker networking covers how containers talk to each other, the host and the outside world. Three networks exist by default, each with its own driver:

| Driver | Behaviour | Use when |
|---|---|---|
| `bridge` (default) | Private network on the host; outbound access works, inbound needs `-p` | Nearly always |
| `host` | Shares the host's network; no container IP of its own | Performance, or many ports |
| `none` (null driver) | No networking at all | Fully isolated jobs |

### Default bridge vs custom bridge

`[122–123]`

| | Default `bridge` | Custom bridge |
|---|---|---|
| Created by | Docker | `docker network create`, or Compose |
| Lookup by container name | No, IP only | **Yes, built-in DNS** |
| Isolation | Every container that names no network | Only the members you choose |

This is why `mongo-express` could reach `mongo` by name. Use a custom bridge for any multi-container app.

**➕ Extra**
- With `host` networking, `-p` is ignored and port conflicts with the host return.
- To reach a service on the **host** from a container, use `host.docker.internal` on Docker Desktop.
- `overlay` networks span several hosts, as in Docker Swarm. Kubernetes solves the same problem with its own network plugins.

**Which address do I use for Mongo?**

| Caller | Address |
|---|---|
| App on the host | `localhost:27017`, requires `-p` |
| App in a container on the same custom network | `mongo:27017`, no `-p` needed |

## 14. Command cheat sheet

**Images**

| Command | Purpose |
|---|---|
| `docker pull IMAGE:TAG` | Download |
| `docker images` | List |
| `docker build -t NAME:TAG .` | Build from a Dockerfile |
| `docker push USER/REPO:TAG` | Publish |
| `docker rmi IMAGE` | Remove |

**Containers**

| Command | Purpose |
|---|---|
| `docker run [options] IMAGE` | Create and start a new container |
| `docker start` / `docker stop CONTAINER` | Start / stop an existing one |
| `docker ps` / `docker ps -a` | List running / all |
| `docker rm CONTAINER` | Remove |
| `docker logs CONTAINER` | View output |
| `docker exec -it CONTAINER /bin/bash` | Open a shell inside |

**Networks**

| Command | Purpose |
|---|---|
| `docker network ls` | List |
| `docker network create NAME` | Create a custom bridge |
| `docker network rm NAME` | Remove |

**Volumes**

| Command | Purpose |
|---|---|
| `docker volume ls` | List |
| `docker volume create NAME` | Create a named volume |
| `docker volume rm NAME` | Remove |
| `docker volume prune` | Remove unused anonymous volumes |

**Compose**

| Command | Purpose |
|---|---|
| `docker compose -f FILE up -d` | Create and start everything |
| `docker compose -f FILE down` | Remove containers and network |

**Account**

| Command | Purpose |
|---|---|
| `docker login` / `docker logout` | Registry authentication |
| `docker -v` | Installed version |

## 15. Corrections at a glance

| The video says | Actually |
|---|---|
| Stopping or restarting a container loses its data | Only **removing** it does |
| Containers on one network talk without a port | They use the container port; no **published** port is needed |
| Indent YAML with tabs | Tabs are invalid; use spaces |
| Put DB credentials in `ENV` in the Dockerfile | They leak with the image; pass them at runtime |
| Two Mongo containers can share a volume | Not on the same data directory |
| Images are very small | Many real ones are hundreds of MB |

## 16. Self-test

1. What is the difference between `docker run` and `docker start`?
2. Why does `exit` stop a `docker run -it ubuntu` container but not one entered through `docker exec`?
3. Two containers both listen on 3306. Is that a conflict? When does it become one?
4. You dockerize the Node app and it can no longer reach `localhost:27017`. Why, and what is the fix?
5. Which of these lose data stored in the container layer: `stop`, `restart`, `rm`, `compose down`?
6. Why copy `package*.json` before the rest of the source?
7. When would you choose a bind mount over a named volume?
8. Why can containers resolve each other by name on a custom bridge but not on the default one?

<details>
<summary>Answers</summary>

1. `run` creates a new container from an image; `start` restarts an existing one.
2. In the first case the shell is PID 1, so the container ends with it. `exec` adds a secondary process.
3. No, each has its own network namespace. It becomes one if both are bound to the same **host** port.
4. `localhost` inside a container is that container. Put both on one custom network and use `mongo:27017`.
5. `rm` and `compose down`.
6. Dependency layers stay cached when only source code changes.
7. When the host must see or edit the files directly, such as live-reloading source in development.
8. Docker's embedded DNS serves container names only on user-defined networks.

</details>
