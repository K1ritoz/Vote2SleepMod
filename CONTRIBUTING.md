# Contributing to Vote2Sleep

First off, thank you for considering contributing to Vote2Sleep! 🎉  
By participating, you help make the mod better for the entire Minecraft community.

---

## Table of Contents

1. [Getting Started](#getting-started)  
2. [Reporting Bugs](#reporting-bugs)  
3. [Feature Requests](#feature-requests)  
4. [Development Guidelines](#development-guidelines)  
5. [Pull Request Process](#pull-request-process)  
6. [Coding Style](#coding-style)  
7. [License](#license)  

---

## Getting Started

1. **Fork** the repository to your own GitHub account.
2. **Clone** your fork:

```bash
git clone https://github.com/your-username/Vote2Sleep.git
````

3. **Navigate** to the project directory:

```bash
cd Vote2Sleep
```

4. **Set up your development environment**:

* Java 17
* Gradle
* Minecraft modding knowledge (Fabric, Forge, Quilt, NeoForge)

5. **Build the project**:

```bash
./gradlew buildAll
```

6. **Run your changes** on a test environment before submitting.

---

## Reporting Bugs

* Check if the issue already exists in [GitHub Issues](https://github.com/K1ritoz/Vote2SleepMod/issues).
* Provide a **clear description** of the problem.
* Include your **Minecraft version**, **mod loader**, and **logs** if possible.
* Steps to reproduce the bug help tremendously.

---

## Feature Requests

Feature requests are welcome! Please open a GitHub issue describing:

* What you want to add
* Why it would benefit the mod
* Any implementation ideas

---

## Development Guidelines

* Keep your work **modular** and **platform-agnostic** whenever possible.
* Platform-specific code goes into the respective module (`fabric/`, `forge/`, `quilt/`, `neoforge/`).
* Always test on at least **one supported Minecraft version** per platform.
* Document public methods and classes using JavaDoc.

---

## Pull Request Process

1. Fork the repository and create a **feature branch**:

```bash
git checkout -b feature/my-feature
```

2. Make your changes in your branch.
3. Ensure **all tests pass** and code is formatted properly.
4. Submit a **Pull Request** against the `main` branch.
5. PR must include:

* A clear description of the changes
* Motivation and context
* Screenshots or logs if relevant

---

## Coding Style

* Use **Java 17 features** where applicable.
* Follow the existing project **package and class structure**.
* Prefer **descriptive variable and method names**.
* Use **spaces for indentation** (4 spaces).
* Keep lines under **120 characters** when possible.
* Write **unit tests** for core logic when applicable.

---

## License

By contributing, you agree that your contributions will be licensed under the **GPL v3** of this project. See [LICENSE](LICENSE) for details.

---

**Thank you for helping make Vote2Sleep better! ❤️**


