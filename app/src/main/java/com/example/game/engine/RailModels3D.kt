package com.example.game.engine

/**
 * Procedural 3D mesh library for authentic Indian Railways rolling stock,
 * infrastructure, stations, signals, and landscape props.
 *
 * Coordinate convention:
 *   +Z = forward direction of travel
 *   +Y = up (rail top = 0.0f)
 *   +X = right
 */
object RailModels3D {

  class AssetBank {
    lateinit var wap7: RailMesh
    lateinit var vandeBharatLoco: RailMesh
    lateinit var wdp4d: RailMesh
    lateinit var lhbCoach: RailMesh
    lateinit var vbCoach: RailMesh
    lateinit var icfCoach: RailMesh
    lateinit var freightWagon: RailMesh
    lateinit var bogie: RailMesh
    lateinit var oheMast: RailMesh
    lateinit var signalPole: RailMesh
    lateinit var whistleBoard: RailMesh
    lateinit var crossingGate: RailMesh
    lateinit var hazardBarricade: RailMesh
    lateinit var stationSection: RailMesh
    lateinit var footbridge: RailMesh
    lateinit var stationBoard: RailMesh
    lateinit var passengerCluster: RailMesh
    lateinit var palmTree: RailMesh
    lateinit var canopyTree: RailMesh
    lateinit var hillPeak: RailMesh
    lateinit var viaductPier: RailMesh
    lateinit var tunnelArch: RailMesh
    lateinit var headlightBeam: RailMesh
    lateinit var glowDisc: RailMesh

    fun initAll() {
      wap7 = buildWap7Loco()
      vandeBharatLoco = buildVandeBharatLoco()
      wdp4d = buildWdp4dLoco()
      lhbCoach = buildCoach(
        body = Rgb(0.76f, 0.14f, 0.14f),
        band = Rgb(0.84f, 0.86f, 0.89f),
        roof = Rgb(0.32f, 0.34f, 0.38f),
        window = Rgb(0.96f, 0.86f, 0.56f),
      )
      vbCoach = buildCoach(
        body = Rgb(0.95f, 0.96f, 0.98f),
        band = Rgb(0.11f, 0.39f, 0.78f),
        roof = Rgb(0.72f, 0.76f, 0.82f),
        window = Rgb(0.10f, 0.16f, 0.24f),
        stripeSaffron = true,
      )
      icfCoach = buildCoach(
        body = Rgb(0.08f, 0.30f, 0.58f),
        band = Rgb(0.93f, 0.91f, 0.82f),
        roof = Rgb(0.36f, 0.39f, 0.43f),
        window = Rgb(0.94f, 0.82f, 0.52f),
      )
      freightWagon = buildFreightWagon()
      bogie = buildBogie()
      oheMast = buildOheMast()
      signalPole = buildSignalPole()
      whistleBoard = buildWhistleBoard()
      crossingGate = buildCrossingGate()
      hazardBarricade = buildHazardBarricade()
      stationSection = buildStationSection()
      footbridge = buildFootbridge()
      stationBoard = buildStationBoard()
      passengerCluster = buildPassengerCluster()
      palmTree = buildPalmTree()
      canopyTree = buildCanopyTree()
      hillPeak = buildHillPeak()
      viaductPier = buildViaductPier()
      tunnelArch = buildTunnelArch()
      headlightBeam = buildHeadlightBeam()
      glowDisc = buildGlowDisc()

      all().forEach { it.upload() }
    }

    private fun all(): List<RailMesh> = listOf(
      wap7, vandeBharatLoco, wdp4d, lhbCoach, vbCoach, icfCoach, freightWagon,
      bogie, oheMast, signalPole, whistleBoard, crossingGate, hazardBarricade,
      stationSection, footbridge, stationBoard, passengerCluster,
      palmTree, canopyTree, hillPeak, viaductPier, tunnelArch, headlightBeam, glowDisc,
    )

    fun release() {
      all().forEach { it.release() }
    }
  }

  private fun buildWap7Loco(): RailMesh {
    val mb = MeshBuilder()
    val white = Rgb(0.94f, 0.95f, 0.97f)
    val crimson = Rgb(0.80f, 0.13f, 0.15f)
    val darkGrey = Rgb(0.18f, 0.21f, 0.25f)
    val roofGrey = Rgb(0.42f, 0.45f, 0.49f)
    val saffron = Rgb(0.98f, 0.56f, 0.12f)
    val glass = Rgb(0.08f, 0.16f, 0.24f)
    val metal = Rgb(0.62f, 0.65f, 0.70f)

    // Underframe & chassis
    mb.addBox(0f, 0.98f, 0f, 3.05f, 0.48f, 15.8f, darkGrey)
    // Main white upper body
    mb.addBox(0f, 2.55f, 0f, 3.12f, 2.65f, 15.2f, white, topColor = roofGrey)
    // Iconic crimson waist stripe
    mb.addBox(0f, 1.88f, 0f, 3.17f, 0.52f, 15.28f, crimson)
    // Saffron accent hairline
    mb.addBox(0f, 2.24f, 0f, 3.18f, 0.14f, 15.3f, saffron)
    // Front & rear chamfered red cab faces
    mb.addBox(0f, 2.45f, 7.62f, 3.02f, 2.45f, 0.22f, crimson, frontColor = white)
    mb.addBox(0f, 2.45f, -7.62f, 3.02f, 2.45f, 0.22f, crimson, backColor = white)
    // Front red cowcatcher / railguard skirt
    mb.addTaperedNose(0f, 0.22f, 0.96f, 0.55f, 7.5f, 8.2f, 1.48f, 1.15f, darkGrey, crimson, darkGrey)
    mb.addBox(0f, 0.96f, 8.05f, 2.86f, 0.34f, 0.35f, crimson)
    // Buffers
    mb.addCylinderY(-0.95f, 0.85f, 1.08f, 8.3f, 0.16f, 0.16f, 6, darkGrey)
    mb.addCylinderY(0.95f, 0.85f, 1.08f, 8.3f, 0.16f, 0.16f, 6, darkGrey)

    // Twin front windshields (slightly proud)
    mb.addBox(-0.68f, 3.12f, 7.75f, 1.02f, 0.72f, 0.08f, glass)
    mb.addBox(0.68f, 3.12f, 7.75f, 1.02f, 0.72f, 0.08f, glass)
    // Rear windshields
    mb.addBox(-0.68f, 3.12f, -7.75f, 1.02f, 0.72f, 0.08f, glass)
    mb.addBox(0.68f, 3.12f, -7.75f, 1.02f, 0.72f, 0.08f, glass)
    // Side cab windows & louver grilles
    for (side in listOf(-1f, 1f)) {
      mb.addBox(side * 1.58f, 3.05f, 6.2f, 0.06f, 0.68f, 1.0f, glass)
      mb.addBox(side * 1.58f, 3.05f, -6.2f, 0.06f, 0.68f, 1.0f, glass)
      mb.addBox(side * 1.58f, 2.85f, 0f, 0.06f, 0.9f, 5.2f, Rgb(0.32f, 0.36f, 0.42f))
    }

    // Sloped white roof cap + AC pods + insulators
    mb.addBox(0f, 4.02f, 0f, 2.7f, 0.28f, 14.6f, roofGrey)
    mb.addBox(0f, 4.24f, 0f, 1.9f, 0.22f, 7.2f, metal)
    // Front twin headlight housing
    mb.addBox(0f, 2.28f, 7.76f, 0.92f, 0.34f, 0.14f, darkGrey)
    mb.addBox(0f, 3.66f, 7.74f, 0.44f, 0.24f, 0.12f, Rgb(1f, 0.95f, 0.78f))
    // Lower marker lights
    mb.addBox(-1.0f, 1.48f, 7.74f, 0.28f, 0.22f, 0.08f, Rgb(1f, 0.95f, 0.78f))
    mb.addBox(1.0f, 1.48f, 7.74f, 0.28f, 0.22f, 0.08f, Rgb(1f, 0.95f, 0.78f))

    // Iconic raised diamond Pantograph touching OHE wire (~5.65m)
    val pz = -4.2f
    mb.addBox(0f, 4.26f, pz, 1.4f, 0.16f, 1.8f, darkGrey)
    mb.addBeam(-0.45f, 4.35f, pz, 0f, 5.0f, pz + 0.9f, 0.09f, crimson)
    mb.addBeam(0.45f, 4.35f, pz, 0f, 5.0f, pz + 0.9f, 0.09f, crimson)
    mb.addBeam(0f, 5.0f, pz + 0.9f, 0f, 5.65f, pz - 0.1f, 0.09f, crimson)
    mb.addBox(0f, 5.68f, pz - 0.1f, 1.65f, 0.08f, 0.26f, darkGrey)

    return mb.build()
  }

  private fun buildVandeBharatLoco(): RailMesh {
    val mb = MeshBuilder()
    val white = Rgb(0.96f, 0.97f, 0.99f)
    val blue = Rgb(0.08f, 0.38f, 0.80f)
    val saffron = Rgb(1.0f, 0.48f, 0.08f)
    val visor = Rgb(0.06f, 0.09f, 0.14f)
    val skirt = Rgb(0.14f, 0.20f, 0.29f)

    // Sleek full-body underframe
    mb.addBox(0f, 0.92f, -0.8f, 3.08f, 0.46f, 14.4f, skirt)
    // Main aerodynamic body
    mb.addBox(0f, 2.52f, -1.0f, 3.16f, 2.68f, 13.8f, white, topColor = Rgb(0.86f, 0.88f, 0.92f))
    // Electric blue lower band + saffron highlight
    mb.addBox(0f, 1.68f, -1.0f, 3.20f, 0.62f, 13.84f, blue)
    mb.addBox(0f, 2.08f, -1.0f, 3.21f, 0.12f, 13.86f, saffron)
    // Aerodynamic tapered bullet nose
    mb.addTaperedNose(0f, 0.80f, 3.85f, 1.85f, 5.9f, 9.6f, 1.56f, 0.92f, white, white, blue)
    mb.addTaperedNose(0f, 0.45f, 1.85f, 0.95f, 5.9f, 9.85f, 1.52f, 0.82f, blue, blue, skirt)
    // Wraparound black cockpit visor on slope
    mb.addTaperedNose(0f, 2.45f, 3.55f, 2.65f, 6.2f, 8.3f, 1.48f, 1.05f, visor, visor, visor)
    // Sleek headlight eyes
    mb.addBox(-0.62f, 1.72f, 9.3f, 0.36f, 0.18f, 0.15f, Rgb(0.95f, 0.98f, 1f))
    mb.addBox(0.62f, 1.72f, 9.3f, 0.36f, 0.18f, 0.15f, Rgb(0.95f, 0.98f, 1f))
    // Side flush tinted glass strip
    for (side in listOf(-1f, 1f)) {
      mb.addBox(side * 1.59f, 2.75f, -1.2f, 0.06f, 0.78f, 11.4f, visor)
    }
    // Roof fairing + raised single-arm pantograph
    mb.addBox(0f, 4.02f, -1.2f, 2.65f, 0.30f, 12.6f, Rgb(0.80f, 0.84f, 0.88f))
    mb.addBeam(0f, 4.2f, -4.5f, 0f, 5.0f, -3.5f, 0.08f, blue)
    mb.addBeam(0f, 5.0f, -3.5f, 0f, 5.65f, -4.4f, 0.08f, blue)
    mb.addBox(0f, 5.68f, -4.4f, 1.6f, 0.08f, 0.24f, skirt)

    return mb.build()
  }

  private fun buildWdp4dLoco(): RailMesh {
    val mb = MeshBuilder()
    val teal = Rgb(0.02f, 0.45f, 0.54f)
    val gold = Rgb(0.99f, 0.76f, 0.08f)
    val navy = Rgb(0.08f, 0.16f, 0.26f)
    val dark = Rgb(0.16f, 0.19f, 0.22f)
    val glass = Rgb(0.08f, 0.15f, 0.22f)

    // Heavy underframe & fuel tank
    mb.addBox(0f, 0.98f, 0f, 3.08f, 0.52f, 16.6f, dark)
    mb.addBox(0f, 0.62f, 0f, 2.2f, 0.60f, 5.4f, navy)
    // Short sloped nose in front
    mb.addTaperedNose(0f, 1.24f, 2.75f, 2.2f, 5.8f, 8.2f, 1.44f, 1.28f, teal, teal, gold)
    // High wide crew cab
    mb.addBox(0f, 2.78f, 4.2f, 3.10f, 2.55f, 3.4f, teal, topColor = navy)
    mb.addBox(-0.68f, 3.22f, 5.92f, 0.98f, 0.68f, 0.08f, glass)
    mb.addBox(0.68f, 3.22f, 5.92f, 0.98f, 0.68f, 0.08f, glass)
    // Long diesel hood behind cab
    mb.addBox(0f, 2.68f, -2.5f, 2.65f, 2.50f, 10.6f, teal, topColor = navy)
    // Iconic gold livery band running full length
    mb.addBox(0f, 1.85f, -1.0f, 3.14f, 0.44f, 14.2f, gold)
    // Exhaust stack & radiator fan domes on roof
    mb.addBox(0f, 4.18f, 0.4f, 0.85f, 0.46f, 1.15f, dark)
    mb.addCylinderY(0f, 3.92f, 4.18f, -3.2f, 0.72f, 0.72f, 8, dark)
    mb.addCylinderY(0f, 3.92f, 4.18f, -5.6f, 0.72f, 0.72f, 8, dark)
    // Bright dual headlight
    mb.addBox(0f, 2.62f, 8.22f, 0.78f, 0.34f, 0.14f, Rgb(1f, 0.95f, 0.75f))
    mb.addBox(0f, 3.68f, 5.92f, 0.50f, 0.24f, 0.12f, Rgb(1f, 0.95f, 0.75f))
    // Cowcatcher
    mb.addTaperedNose(0f, 0.25f, 0.95f, 0.5f, 7.6f, 8.55f, 1.48f, 1.12f, dark, gold, dark)
    return mb.build()
  }

  private fun buildCoach(
    body: Rgb,
    band: Rgb,
    roof: Rgb,
    window: Rgb,
    stripeSaffron: Boolean = false,
  ): RailMesh {
    val mb = MeshBuilder()
    val dark = Rgb(0.16f, 0.18f, 0.22f)
    // Underframe
    mb.addBox(0f, 0.96f, 0f, 3.04f, 0.46f, 17.6f, dark)
    // Main shell
    mb.addBox(0f, 2.52f, 0f, 3.12f, 2.64f, 17.5f, body, topColor = roof)
    // Horizontal livery band
    mb.addBox(0f, 2.45f, 0f, 3.16f, 0.88f, 17.54f, band)
    if (stripeSaffron) {
      mb.addBox(0f, 1.92f, 0f, 3.18f, 0.14f, 17.55f, Rgb(1.0f, 0.48f, 0.08f))
    }
    // Rounded roof fairing
    mb.addBox(0f, 3.96f, 0f, 2.75f, 0.28f, 17.4f, roof)
    // Roof AC pods
    mb.addBox(0f, 4.18f, 4.2f, 1.75f, 0.22f, 2.6f, Rgb(0.60f, 0.63f, 0.68f))
    mb.addBox(0f, 4.18f, -4.2f, 1.75f, 0.22f, 2.6f, Rgb(0.60f, 0.63f, 0.68f))
    // Passenger windows along both sides
    for (side in listOf(-1f, 1f)) {
      var wz = -6.8f
      while (wz <= 6.81f) {
        mb.addBox(side * 1.59f, 2.56f, wz, 0.06f, 0.62f, 1.15f, window)
        wz += 1.92f
      }
      // Door recesses near ends
      mb.addBox(side * 1.58f, 2.15f, 8.05f, 0.08f, 1.92f, 0.82f, Rgb(0.28f, 0.30f, 0.34f))
      mb.addBox(side * 1.58f, 2.15f, -8.05f, 0.08f, 1.92f, 0.82f, Rgb(0.28f, 0.30f, 0.34f))
    }
    // Vestibule gangway bellows at ends
    mb.addBox(0f, 2.3f, 8.95f, 1.55f, 2.25f, 0.45f, Rgb(0.14f, 0.14f, 0.16f))
    return mb.build()
  }

  private fun buildFreightWagon(): RailMesh {
    val mb = MeshBuilder()
    val rust = Rgb(0.45f, 0.18f, 0.14f)
    val dark = Rgb(0.18f, 0.19f, 0.22f)
    val coal = Rgb(0.10f, 0.11f, 0.13f)
    mb.addBox(0f, 0.92f, 0f, 3.0f, 0.40f, 12.2f, dark)
    mb.addBox(0f, 2.15f, 0f, 3.04f, 2.1f, 12.0f, rust, topColor = coal)
    // Vertical structural ribs
    for (rz in -5..5 step 2) {
      mb.addBox(1.55f, 2.15f, rz.toFloat(), 0.12f, 2.12f, 0.16f, dark)
      mb.addBox(-1.55f, 2.15f, rz.toFloat(), 0.12f, 2.12f, 0.16f, dark)
    }
    return mb.build()
  }

  private fun buildBogie(): RailMesh {
    val mb = MeshBuilder()
    val frame = Rgb(0.18f, 0.20f, 0.24f)
    val wheel = Rgb(0.32f, 0.34f, 0.38f)
    mb.addBox(0f, 0.56f, 0f, 2.25f, 0.28f, 3.2f, frame)
    for (wz in listOf(-1.05f, 1.05f)) {
      mb.addWheelX(-0.88f, 0.50f, wz, 0.50f, 0.18f, 8, wheel)
      mb.addWheelX(0.88f, 0.50f, wz, 0.50f, 0.18f, 8, wheel)
      mb.addBox(0f, 0.50f, wz, 1.8f, 0.12f, 0.12f, frame)
    }
    return mb.build()
  }

  private fun buildOheMast(): RailMesh {
    val mb = MeshBuilder()
    val steel = Rgb(0.42f, 0.46f, 0.52f)
    val rust = Rgb(0.34f, 0.37f, 0.42f)
    val insulator = Rgb(0.62f, 0.30f, 0.18f)
    // Left and right portal masts spanning double track (-4.8m .. +4.8m)
    mb.addBox(-4.9f, 3.55f, 0f, 0.28f, 7.6f, 0.28f, steel)
    mb.addBox(4.9f, 3.55f, 0f, 0.28f, 7.6f, 0.28f, steel)
    // Overhead cross boom gantry beam
    mb.addBox(0f, 6.85f, 0f, 10.1f, 0.28f, 0.22f, rust)
    // Contact wire drop hangers over both tracks (-2.35 and +2.35)
    for (tx in listOf(-2.35f, 2.35f)) {
      mb.addBox(tx, 6.28f, 0f, 0.12f, 1.05f, 0.12f, steel)
      mb.addCylinderY(tx, 6.42f, 6.65f, 0f, 0.12f, 0.12f, 6, insulator)
      mb.addBox(tx, 5.76f, 0f, 0.55f, 0.08f, 0.08f, Rgb(0.22f, 0.24f, 0.28f))
    }
    return mb.build()
  }

  private fun buildSignalPole(): RailMesh {
    val mb = MeshBuilder()
    val dark = Rgb(0.14f, 0.16f, 0.19f)
    val white = Rgb(0.90f, 0.90f, 0.90f)
    mb.addCylinderY(0f, -0.3f, 5.8f, 0f, 0.14f, 0.12f, 6, white)
    // Black stripes
    mb.addCylinderY(0f, 1.2f, 1.8f, 0f, 0.15f, 0.15f, 6, dark)
    mb.addCylinderY(0f, 3.0f, 3.6f, 0f, 0.15f, 0.15f, 6, dark)
    // Signal head housing facing approaching driver (-Z)
    mb.addBox(0f, 5.45f, 0.12f, 0.68f, 1.85f, 0.45f, dark)
    // White back plate border
    mb.addBox(0f, 5.45f, 0.36f, 0.88f, 2.05f, 0.06f, white)
    return mb.build()
  }

  private fun buildWhistleBoard(): RailMesh {
    val mb = MeshBuilder()
    val yellow = Rgb(1.0f, 0.80f, 0.12f)
    val black = Rgb(0.10f, 0.10f, 0.12f)
    mb.addBox(0f, 1.4f, 0f, 0.14f, 3.0f, 0.14f, black)
    mb.addBox(0f, 2.85f, -0.05f, 1.05f, 1.05f, 0.12f, yellow)
    mb.addBox(0f, 2.85f, -0.12f, 0.72f, 0.16f, 0.04f, black)
    return mb.build()
  }

  private fun buildCrossingGate(): RailMesh {
    val mb = MeshBuilder()
    val yellow = Rgb(0.98f, 0.78f, 0.10f)
    val black = Rgb(0.12f, 0.12f, 0.15f)
    val road = Rgb(0.28f, 0.29f, 0.31f)
    // Asphalt road crossing slab across tracks
    mb.addBox(0f, -0.12f, 0f, 34f, 0.16f, 5.6f, road)
    // Striped boom barrier poles on both sides
    for (side in listOf(-1f, 1f)) {
      mb.addBox(side * 6.8f, 1.2f, -2.5f, 0.32f, 2.6f, 0.32f, yellow)
      mb.addBox(side * 6.8f, 1.55f, 0f, 0.18f, 0.18f, 5.4f, yellow)
      mb.addBox(side * 6.8f, 1.55f, -1.2f, 0.20f, 0.20f, 1.1f, black)
      mb.addBox(side * 6.8f, 1.55f, 1.2f, 0.20f, 0.20f, 1.1f, black)
    }
    return mb.build()
  }

  private fun buildHazardBarricade(): RailMesh {
    val mb = MeshBuilder()
    val orange = Rgb(1.0f, 0.42f, 0.05f)
    val white = Rgb(0.95f, 0.95f, 0.96f)
    val dark = Rgb(0.16f, 0.18f, 0.20f)
    // Twin sawhorse striped barricades across a single track
    for (zOff in listOf(0f, 12f)) {
      mb.addBox(-1.1f, 0.85f, zOff, 0.18f, 1.7f, 0.18f, dark)
      mb.addBox(1.1f, 0.85f, zOff, 0.18f, 1.7f, 0.18f, dark)
      mb.addBox(0f, 1.25f, zOff, 2.55f, 0.42f, 0.18f, orange)
      mb.addBox(-0.6f, 1.25f, zOff - 0.10f, 0.45f, 0.42f, 0.04f, white)
      mb.addBox(0.6f, 1.25f, zOff - 0.10f, 0.45f, 0.42f, 0.04f, white)
      mb.addBox(0f, 1.85f, zOff, 0.34f, 0.28f, 0.28f, Rgb(1.0f, 0.72f, 0.08f))
    }
    return mb.build()
  }

  private fun buildStationSection(): RailMesh {
    val mb = MeshBuilder()
    val platformStone = Rgb(0.66f, 0.63f, 0.58f)
    val platformEdge = Rgb(0.98f, 0.78f, 0.14f)
    val canopyRoof = Rgb(0.24f, 0.42f, 0.62f)
    val pillar = Rgb(0.20f, 0.30f, 0.44f)
    val warmLamp = Rgb(1.0f, 0.90f, 0.64f)

    // Raised concrete platform (length 22m, tiled repeatedly to build full 154m station!)
    mb.addBox(0f, 0.42f, 0f, 6.2f, 1.1f, 22.0f, platformStone, topColor = Rgb(0.72f, 0.70f, 0.65f))
    // Iconic yellow safety tactile edge
    mb.addBox(2.92f, 0.98f, 0f, 0.34f, 0.06f, 22.0f, platformEdge)
    mb.addBox(-2.92f, 0.98f, 0f, 0.34f, 0.06f, 22.0f, platformEdge)
    // Canopy pillars & pitched tin roof
    for (pz in listOf(-7.5f, 0f, 7.5f)) {
      mb.addBox(-0.6f, 2.75f, pz, 0.34f, 3.6f, 0.34f, pillar)
    }
    mb.addBox(-0.4f, 4.72f, 0f, 5.4f, 0.26f, 22.2f, canopyRoof, topColor = Rgb(0.35f, 0.52f, 0.70f))
    // Platform underside glowing strip lamps
    mb.addBox(1.4f, 4.52f, 0f, 0.22f, 0.10f, 6.0f, warmLamp)
    return mb.build()
  }

  private fun buildFootbridge(): RailMesh {
    val mb = MeshBuilder()
    val steel = Rgb(0.25f, 0.35f, 0.48f)
    val roof = Rgb(0.72f, 0.22f, 0.18f)
    mb.addBox(0f, 7.95f, 0f, 19.5f, 0.45f, 3.8f, steel)
    mb.addBox(0f, 9.2f, 1.8f, 19.5f, 2.1f, 0.18f, steel)
    mb.addBox(0f, 9.2f, -1.8f, 19.5f, 2.1f, 0.18f, steel)
    mb.addBox(0f, 10.45f, 0f, 19.8f, 0.28f, 4.2f, roof)
    mb.addBox(-8.8f, 3.8f, 0f, 0.8f, 8.2f, 3.2f, steel)
    mb.addBox(8.8f, 3.8f, 0f, 0.8f, 8.2f, 3.2f, steel)
    return mb.build()
  }

  private fun buildStationBoard(): RailMesh {
    val mb = MeshBuilder()
    val yellow = Rgb(0.99f, 0.80f, 0.14f)
    val black = Rgb(0.10f, 0.11f, 0.14f)
    // Iconic Indian Railways yellow-and-black enamel station nameboard
    mb.addBox(-2.0f, 1.7f, 0f, 0.18f, 2.4f, 0.18f, black)
    mb.addBox(2.0f, 1.7f, 0f, 0.18f, 2.4f, 0.18f, black)
    mb.addBox(0f, 2.65f, 0f, 4.6f, 1.25f, 0.22f, yellow)
    mb.addBox(0f, 2.65f, 0f, 4.72f, 0.14f, 0.26f, black)
    mb.addBox(0f, 3.25f, 0f, 4.72f, 0.12f, 0.26f, black)
    mb.addBox(0f, 2.05f, 0f, 4.72f, 0.12f, 0.26f, black)
    return mb.build()
  }

  private fun buildPassengerCluster(): RailMesh {
    val mb = MeshBuilder()
    val colors = listOf(
      Rgb(0.88f, 0.28f, 0.22f),
      Rgb(0.16f, 0.48f, 0.82f),
      Rgb(0.96f, 0.72f, 0.16f),
      Rgb(0.18f, 0.64f, 0.44f),
    )
    val skin = Rgb(0.62f, 0.42f, 0.30f)
    val positions = listOf(-1.2f to -2.2f, 0.5f to -0.6f, -0.4f to 1.6f, 1.0f to 3.4f)
    positions.forEachIndexed { i, (px, pz) ->
      val shirt = colors[i % colors.size]
      mb.addBox(px, 1.48f, pz, 0.42f, 0.88f, 0.28f, shirt)
      mb.addBox(px, 2.10f, pz, 0.26f, 0.28f, 0.26f, skin)
    }
    return mb.build()
  }

  private fun buildPalmTree(): RailMesh {
    val mb = MeshBuilder()
    val trunk = Rgb(0.42f, 0.30f, 0.20f)
    val leaf = Rgb(0.14f, 0.44f, 0.18f)
    val leafLight = Rgb(0.24f, 0.56f, 0.20f)
    mb.addCylinderY(0f, 0f, 7.6f, 0f, 0.32f, 0.16f, 6, trunk)
    // Frond crown
    val angles = listOf(0f, 1.05f, 2.1f, 3.15f, 4.2f, 5.25f)
    angles.forEachIndexed { idx, a ->
      val dx = kotlin.math.cos(a) * 3.4f
      val dz = kotlin.math.sin(a) * 3.4f
      val c = if (idx % 2 == 0) leaf else leafLight
      mb.addTri(0f, 7.9f, 0f, dx, 6.2f, dz, dx * 0.55f - dz * 0.22f, 7.1f, dz * 0.55f + dx * 0.22f, c)
      mb.addTri(0f, 7.9f, 0f, dx * 0.55f + dz * 0.22f, 7.1f, dz * 0.55f - dx * 0.22f, dx, 6.2f, dz, c)
    }
    return mb.build()
  }

  private fun buildCanopyTree(): RailMesh {
    val mb = MeshBuilder()
    val trunk = Rgb(0.36f, 0.24f, 0.16f)
    val dark = Rgb(0.13f, 0.36f, 0.15f)
    val light = Rgb(0.22f, 0.49f, 0.19f)
    mb.addCylinderY(0f, 0f, 3.6f, 0f, 0.38f, 0.24f, 6, trunk)
    mb.addBox(0f, 4.8f, 0f, 4.2f, 2.7f, 4.0f, dark, topColor = light)
    mb.addBox(0.8f, 6.0f, -0.4f, 2.8f, 1.8f, 2.8f, light)
    return mb.build()
  }

  private fun buildHillPeak(): RailMesh {
    val mb = MeshBuilder()
    val base = Rgb(1f, 1f, 1f) // tinted at draw time via emissive/color or baked
    // Actually we bake neutral stone-green; renderer draws route-specific terrain color via mesh?
    // Even better: draw subtle sunlit pyramid ridge!
    val r = 1f
    val h = 1f
    mb.addTri(-r, 0f, r, r, 0f, r, 0f, h, 0f, Rgb(0.26f, 0.38f, 0.28f))
    mb.addTri(r, 0f, r, r, 0f, -r, 0f, h, 0f, Rgb(0.22f, 0.34f, 0.26f))
    mb.addTri(r, 0f, -r, -r, 0f, -r, 0f, h, 0f, Rgb(0.18f, 0.29f, 0.24f))
    mb.addTri(-r, 0f, -r, -r, 0f, r, 0f, h, 0f, Rgb(0.24f, 0.36f, 0.27f))
    return mb.build()
  }

  private fun buildViaductPier(): RailMesh {
    val mb = MeshBuilder()
    val stone = Rgb(0.56f, 0.50f, 0.44f)
    val darkStone = Rgb(0.42f, 0.38f, 0.34f)
    // Parapet walls flanking track bed + heavy stone piers descending into gorge
    mb.addBox(-5.2f, 0.65f, 0f, 0.55f, 1.55f, 22f, stone)
    mb.addBox(5.2f, 0.65f, 0f, 0.55f, 1.55f, 22f, stone)
    mb.addBox(0f, -0.55f, 0f, 10.8f, 0.85f, 22f, darkStone)
    mb.addBox(0f, -7.5f, 0f, 7.6f, 13.5f, 3.6f, stone)
    return mb.build()
  }

  private fun buildTunnelArch(): RailMesh {
    val mb = MeshBuilder()
    val rock = Rgb(0.24f, 0.22f, 0.21f)
    val concrete = Rgb(0.42f, 0.41f, 0.39f)
    // Left wall, right wall, curved roof slab enclosing double track
    mb.addBox(-6.6f, 3.8f, 0f, 2.4f, 8.2f, 18.5f, rock)
    mb.addBox(6.6f, 3.8f, 0f, 2.4f, 8.2f, 18.5f, rock)
    mb.addBox(0f, 8.2f, 0f, 15.6f, 2.2f, 18.5f, rock, topColor = concrete)
    // Tunnel portal concrete collar
    mb.addBox(-5.5f, 3.8f, -9.1f, 0.6f, 8.0f, 0.6f, concrete)
    mb.addBox(5.5f, 3.8f, -9.1f, 0.6f, 8.0f, 0.6f, concrete)
    mb.addBox(0f, 7.25f, -9.1f, 11.8f, 0.85f, 0.6f, concrete)
    return mb.build()
  }

  private fun buildHeadlightBeam(): RailMesh {
    val mb = MeshBuilder()
    val glow = Rgb(1.0f, 0.94f, 0.72f)
    mb.addTri(-0.6f, 0.25f, 0f, 0.6f, 0.25f, 0f, 6.2f, 0.08f, 48f, glow, Triple(0f, 1f, 0f))
    mb.addTri(-0.6f, 0.25f, 0f, 6.2f, 0.08f, 48f, -6.2f, 0.08f, 48f, glow, Triple(0f, 1f, 0f))
    return mb.build()
  }

  private fun buildGlowDisc(): RailMesh {
    val mb = MeshBuilder()
    val white = Rgb(1f, 1f, 1f)
    val r = 0.28f
    mb.addQuad(-r, -r, 0f, r, -r, 0f, r, r, 0f, -r, r, 0f, white)
    return mb.build()
  }
}
