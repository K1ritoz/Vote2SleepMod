# Vote2Sleep

[![License: GPL v3](https://img.shields.io/badge/License-GPL%20v3-blue.svg)](LICENSE)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.16--1.21.8-brightgreen.svg)](https://minecraft.net)
[![Mod Loaders](https://img.shields.io/badge/Loaders-Fabric%20%7C%20Forge%20%7C%20Quilt%20%7C%20NeoForge-orange.svg)](#compatibility)

A modern, cross-platform sleep voting mod for Minecraft that allows players to democratically skip the night or clear storms through a voting system.

## ✨ Features

- **🗳️ Democratic Sleep Voting**: Players can vote to skip night or clear storms
- **🌍 Multi-World Support**: Enable/disable per world with individual settings
- **📊 Visual Feedback**: Boss bars, titles, action bars, and particle effects
- **⚡ Platform Agnostic**: Works on Fabric, Forge, Quilt, and NeoForge
- **🔧 Highly Configurable**: Extensive configuration options
- **🎯 Smart Requirements**: Configurable vote percentages and player minimums
- **🎮 Admin Controls**: Force skip, cancel votes, and manage worlds
- **🔊 Audio-Visual Effects**: Customizable sounds and particle effects
- **⏱️ Vote Timeouts**: Automatic vote expiration
- **🚫 Exemption System**: Exclude players by game mode or permission

## 🚀 Quick Start

### Installation

1. **Download** the appropriate version for your mod loader from [Releases](https://github.com/K1ritoz/Vote2SleepMod/releases) or [Modrinth](https://modrinth.com/project/vote2sleep-mod)
2. **Place** the mod file in your `mods` folder
3. **Start** your server/client
4. **Enable** Vote2Sleep in desired worlds using `/sleep enable`

### Basic Usage

```bash
# Vote to skip night or clear storm
/sleep

# Check voting status
/sleep status

# Enable in current world (admin)
/sleep enable

# View help
/sleep help
```

## 📋 Commands

| Command | Permission | Description                         |
|---------|-----------|-------------------------------------|
| `/sleep` | `vote2sleep.use` | Cast a sleep vote                   |
| `/sleep status` | `vote2sleep.use` | View current vote status            |
| `/sleep enable` | `vote2sleep.admin` | Enable/Disable mod in current world |
| `/sleep reload` | `vote2sleep.admin` | Reload configuration                |
| `/sleep help` | `vote2sleep.use` | Show help message                   |

**Aliases:** `/v2s`, `/vote2sleep`

## ⚙️ Configuration

Vote2Sleep uses JSON configuration files located in the `config/vote2sleep/` directory:

### Main Configuration (`vote2sleep.json`)

```json
{
  "language": "en_us",
  "votePercentage": 0.5,
  "minimumPlayers": 1,
  "maximumPlayers": -1,
  "skipDelaySeconds": 3,
  "voteTimeoutSeconds": 60,
  "allowStormSkip": true,
  "allowNightSkip": true,
  "resetStatistics": true,
  "healPlayers": false,
  "feedPlayers": false,
  "clearWeather": true,
  "displaySettings": {
    "bossBar": {
      "enabled": true,
      "color": "BLUE",
      "style": "PROGRESS"
    },
    "actionBar": {
      "enabled": true
    },
    "chat": {
      "enabled": true
    },
    "sounds": {
      "enabled": true,
      "voteSound": "minecraft:block.note_block.chime",
      "skipSound": "minecraft:entity.experience_orb.pickup"
    },
    "title": {
      "enabled": true
    }
  },
  "advancedSettings": {
    "debugMode": false,
    "exemptGameModes": [
      "SPECTATOR",
      "CREATIVE"
    ],
    "exemptPermissions": [
      "vote2sleep.exempt"
    ],
    "bedInteraction": true
  }
}
```

### World Configuration (`worlds.json`)

World-specific settings are automatically managed through commands, but can be edited manually:

```json
{
  "minecraft:customWorldExample": {
    "enabled": true,
    "votePercentage": 0.5,
    "minimumPlayers": 1,
    "maximumPlayers": -1,
    "allowStormSkip": true,
    "allowNightSkip": true
  }
}
```

## 🔧 Compatibility

### Minecraft Versions
- **1.16.5** - **1.21.8**

### Mod Loaders

| Loader | Versions | Status |
|--------|----------|--------|
| **Fabric** | 1.16+    | ✅ Full Support |
| **Quilt** | 1.19+    | ✅ Full Support |
| **Forge** | 1.17+    | ✅ Full Support |
| **NeoForge** | 1.20+    | ✅ Full Support |

## 🏗️ Development

### Building from Source

```bash
# Clone repository
git clone https://github.com/K1ritoz/Vote2SleepMod.git
cd Vote2Sleep

# Build all platforms
./gradlew buildAll

# Build specific platform
./gradlew :fabric:1.21:build
```

### Project Structure

```
Vote2Sleep/
├── common/               # Shared logic
├── fabric/1.16           # Fabric 1.16.5
├── fabric/1.17           # Fabric 1.17.1
├── fabric/1.18           # Fabric 1.18.2
├── fabric/1.19           # Fabric 1.19.4
├── fabric/1.20           # Fabric 1.20.4
├── fabric/1.21           # Fabric 1.21.4
├── quilt/1.19            # Quilt 1.19+
├── quilt/1.20            # Quilt 1.20+
├── quilt/1.21            # Quilt 1.21+
├── forge/1.17            # Forge 1.17.1
├── forge/1.18            # Forge 1.18.2
├── forge/1.19            # Forge 1.19.4
├── forge/1.20            # Forge 1.20.4
├── forge/1.21            # Forge 1.21.4
├── neoforge/1.20         # NeoForge 1.20.4
└── neoforge/1.21         # NeoForge 1.21.4
```

### API Usage

Vote2Sleep provides a comprehensive API for other mods:

```java
// Get the Vote2Sleep API instance
Vote2SleepAPI api = Vote2SleepAPI.getInstance();

// Check if the API is initialized
if (!api.isInitialized()) {
        System.out.println("Vote2Sleep is not initialized yet!");
}

// Check voting status for a world
Map<String, Integer> voteStatus = api.getVoteStatus(worldObject);
int currentVotes = voteStatus.get("current");   // Number of current votes
int requiredVotes = voteStatus.get("required"); // Number of votes required

// Check if a player has voted
boolean hasVoted = api.hasPlayerVoted(playerObject);

// Start a sleep vote programmatically
boolean voteStarted = api.startSleepVote(playerObject, worldObject);

// Remove a player's vote programmatically
api.removeSleepVote(playerObject, worldObject);

// Clear all votes in a specific world
api.clearVotes(worldObject);

// Register a custom vote event handler
api.registerVoteEventHandler(event -> {
        System.out.println(event.getPlayerName() + " voted to skip the night!");
        });
```

## 🎯 How It Works

1. **Player enters bed** → Automatic vote casting (if enabled world)
2. **Vote requirements met** → Countdown begins (configurable delay)
3. **Night skip executed** → World time advances, weather clears, effects play
4. **Player benefits applied** → Healing, feeding, phantom timer reset (if enabled)

### Vote Requirements

The number of required votes is calculated as:
```
required = ceil(eligible_players × vote_percentage)
required = max(required, minimum_players)
required = min(required, maximum_players) // if max > 0
```

Where `eligible_players` excludes:
- Players in exempt game modes (SPECTATOR, CREATIVE by default)
- Players with exempt permissions

## 🌟 Advanced Features

### Multi-World Configuration

Each world can have individual settings:
- Vote percentage requirements
- Enabled/disabled status

### Visual Effects

- **Boss Bar**: Shows vote progress to all players
- **Titles**: Dramatic night skip announcements
- **Particles**: Happy villager particles on vote, end rod particles on skip
- **Action Bar**: Real-time vote updates
- **Lightning**: Visual-only lightning effects during skip

## 🐛 Troubleshooting

### Common Issues

**Q: Votes aren't working**
- Ensure the world is enabled: `/sleep enable`
- Check if it's night time or stormy
- Verify player isn't exempt (gamemode/permissions)

**Q: Boss bar not showing**
- Check `display.boss_bar.enabled` in config
- Ensure players are in the same world as voters

**Q: Mod not loading**
- Verify correct mod loader and Minecraft version
- Check for conflicting mods
- Review server logs for errors

**Q: Commands not working**
- Check player has required permissions
- Verify command syntax with `/sleep help`

### Debug Mode

Enable debug mode in config for detailed logging:
```json
{
  "advanced": {
    "debug_mode": true
  }
}
```

## 🤝 Contributing

We welcome contributions! Please see our [Contributing Guidelines](CONTRIBUTING.md) for details.

### Development Setup

1. **Fork** the repository
2. **Clone** your fork
3. **Create** a feature branch
4. **Make** your changes
5. **Test** across platforms
6. **Submit** a pull request

### Code Style

- Use Java 17 features where appropriate
- Follow existing code style and structure
- Add comprehensive JavaDoc comments
- Write platform-agnostic code in `common/`
- Platform-specific code in respective modules

## 🔐 Permissions

### Default Permissions

| Permission          | Default | Description                           |
|---------------------|--------|---------------------------------------|
| `vote2sleep.use`    | `true` | Basic voting commands                 |
| `vote2sleep.admin`  | `op`   | Admin commands (enable/disable/reload) |
| `vote2sleep.status` | `true` | View status                           |
| `vote2sleep.cancel` | `op`   | Cancel votes                          |
| `vote2sleep.reload`  | `op`   | Reload configuration                  |
| `vote2sleep.exempt` | `false` | Exempt from voting requirements       |
| `vote2sleep.help`   | `true` | View help message                     |

## 🌐 Internationalization

Currently supported languages:
- **English** (en)
- **Portuguese (Brazil)** (pt_br)
- **Spanish** (es_es)

More languages planned! Contributions welcome for translations.

## 📄 License

This project is licensed under the GPL v3 License - see the [LICENSE](LICENSE) file for details.

## 📞 Support

- **GitHub Issues**: [Report bugs](https://github.com/K1ritoz/Vote2SleepMod/issues)
- **Modrinth**: [Project page](https://modrinth.com/mod/vote2sleep-mod)

---

**Made with ❤️ for the Minecraft community**
