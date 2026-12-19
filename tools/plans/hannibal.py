from planlib import obj, build

EL = (0.034, 0.03, 0.014)
RIDER = (0.02, 0.022, 0.007)
MAN = (0.011, 0.016, 0.006)

def mover(id, label, model, size, color, route, info, src, **kw):
    """route: absolute position per moment, None = hidden. Offsets are relative to the first shown position."""
    first = next(p for p in route if p is not None)
    vis = {i for i, p in enumerate(route) if p is not None}
    off = {i: (round(p[0] - first[0], 4), round(p[1] - first[1], 4)) for i, p in enumerate(route) if p is not None}
    return obj(id, label, model=model, size=size, pos=first, color=color, vis=vis, off=off, info=info, src=src, **kw)

objects = [
    # The map: sea and Spain in the west, the Rhône, the Alps at the back, the plains of Italy in the east.
    obj("sea", "Mediterranean Sea", model="pond", size=(0.1, 0.002, 0.035), pos=(-0.06, 0.125), color="#2F6E9A", vis={0},
        info="The western Mediterranean. After the First Punic War Rome controlled the sea, so Hannibal chose the long way over land.",
        src=["polybius", "britannica"]),
    obj("roman_fleet", "Roman warships", model="galley", size=(0.05, 0.03, 0.013), pos=(-0.045, 0.126), elev=0.001, color="#7A2626", vis={0},
        info="Roman warships. Since winning the First Punic War, Rome ruled the sea between Italy, Sicily and Africa - an invasion by sea would have met them first.",
        src=["britannica"]),
    obj("carthago_nova", "Carthago Nova", model="town", size=(0.055, 0.028, 0.045), pos=(-0.115, 0.04), color="#D8C39A", vis={0, 1},
        info="Carthago Nova - 'New Carthage', today's Cartagena in Spain - was the Carthaginian base in Spain. Hannibal's army set out from here in spring 218 BC.",
        src=["carthago", "polybius"]),
    obj("rhone", "River Rhône", shape="box", size=(0.016, 0.0015, 0.24), pos=(-0.06, -0.01), color="#3B7FB0",
        info="The Rhône: wide and fast. Polybius describes the crossing, probably somewhere north of today's Avignon. Gauls waited on the far bank; Hannibal sent troops upstream to attack them from behind.",
        src=["polybius", "wiki_crossing"]),
    obj("tree_1", "Forest", model="tree", size=(0.016, 0.03, 0.016), pos=(-0.1, -0.07), color="#3F6B35", group="forest",
        info="The forested banks of the Rhône valley.", src=["wiki_crossing"]),
    obj("tree_2", "Forest", model="tree", size=(0.014, 0.026, 0.014), pos=(-0.082, -0.095), color="#4A7A3C", group="forest",
        info="The forested banks of the Rhône valley.", src=["wiki_crossing"]),
    obj("alps_w", "The Alps", model="mountain", size=(0.1, 0.08, 0.08), pos=(-0.005, -0.105), color="#7D756C",
        info="The Alps. Hannibal never wrote down his route, and historians still argue which pass the army used - more than a dozen have been suggested.",
        src=["wiki_crossing"]),
    obj("alps_e", "The Alps", model="mountain", size=(0.09, 0.07, 0.075), pos=(0.1, -0.1), color="#857C72",
        info="Candidate passes include the Col de la Traversette, the Col du Clapier, the Mont Cenis and the Little St Bernard. None has produced a clear archaeological find.",
        src=["wiki_crossing", "traversette"]),
    obj("pass", "Top of the pass", model="hill", size=(0.05, 0.02, 0.05), pos=(0.05, -0.085), color="#E8EEF2",
        info="The top of the pass, in late autumn. Polybius says snow already lay on the summit; the army camped there for two days to rest and wait for stragglers.",
        src=["polybius"]),
    obj("italy", "Plains of northern Italy", shape="box", size=(0.09, 0.002, 0.07), pos=(0.1, 0.05), color="#7FB069",
        info="The Po valley in northern Italy. Here Hannibal hoped to win allies among the Gallic tribes who had been fighting Rome.",
        src=["polybius", "britannica"]),
    obj("trebia", "River Trebia", shape="box", size=(0.014, 0.0015, 0.1), pos=(0.04, 0.09), color="#9DB8C8", vis={7},
        info="The Trebia, a tributary of the Po. In December 218 BC Hannibal lured the Roman army across the icy river and defeated it.",
        src=["trebia", "polybius"]),

    # The army, travelling from moment to moment.
    mover("hannibal", "Hannibal Barca", "ancient_rider", RIDER, "#6E1E1E",
          [(-0.095, 0.078), (-0.03, 0.035), (0.0, -0.035), (0.045, -0.045), None, (0.07, -0.035), (0.085, 0.04), (0.11, 0.1)],
          "Hannibal Barca, about 29 years old, son of the general Hamilcar. He planned the march over the Alps to surprise Rome in Italy. His words here are imagined.",
          ["polybius", "britannica"], speaker="Hannibal Barca (imagined)",
          speech={0: "Rome expects us by sea. So we will come from the mountains."}),
    mover("elephant_1", "War elephant", "elephant", EL, "#8E8A86",
          [(-0.11, 0.095), None, (-0.03, -0.04), (0.01, -0.05), None, (0.035, -0.04), (0.06, 0.06), (0.07, 0.075)],
          "One of Hannibal's 37 war elephants - probably small North African forest elephants, an extinct kind. Each had a driver, the mahout. His words here are imagined.",
          ["polybius", "wiki_crossing"], group="elephants", speaker="A mahout, elephant driver (imagined)",
          speech={7: "They carried us over the mountains. The winter took them anyway."}),
    mover("elephant_2", "War elephant", "elephant", EL, "#96918C",
          [(-0.115, 0.0), (-0.02, 0.065), (-0.025, -0.015), (0.075, -0.05), None, (0.03, -0.015), (0.1, 0.07), (0.075, 0.12)],
          "Ancient writers give the number: 37 elephants left Spain with the army. Polybius says that almost all of them survived the Alps.",
          ["polybius"], group="elephants"),
    mover("soldier_1", "Young Carthaginian soldier", "warrior", MAN, "#B5651D",
          [(-0.077, 0.082), (-0.04, 0.012), (0.02, -0.03), (0.03, -0.03), None, (0.098, -0.03), (0.11, 0.035), (0.105, 0.075)],
          "Hannibal's army mixed Africans, Spaniards and, later, Gauls. Many of them had never seen high mountains or snow. His words here are imagined.",
          ["polybius", "livy"], speaker="A young Carthaginian soldier (imagined)",
          speech={3: "They were above us. You couldn't see them, only the stones coming."}),
    mover("soldier_2", "Spanish infantry", "warrior", MAN, "#9C5A2B",
          [(-0.08, 0.0), (-0.035, -0.015), (0.012, -0.012), (0.06, -0.03), None, (0.1, -0.008), None, None],
          "Spanish foot soldiers. Many men were lost on the way - in fights, to cold and hunger, and through desertion.",
          ["polybius"]),
    mover("cavalry", "Numidian cavalry", "ancient_rider", RIDER, "#C8B07A",
          [(-0.1, -0.025), (-0.02, 0.0), (-0.005, 0.005), (-0.01, -0.03), None, (0.055, -0.015), (0.07, 0.025), (0.09, 0.135)],
          "Numidian horsemen from North Africa, Hannibal's best cavalry. They rode without saddles or bridles.",
          ["polybius", "britannica"]),

    # Scene 2: the Rhône crossing.
    obj("raft", "Earth-covered raft", shape="box", size=(0.04, 0.004, 0.022), pos=(-0.06, 0.0), color="#8B6B45", vis={1},
        info="Polybius: the engineers built huge rafts, fixed them to the bank like a jetty and covered them with earth, so the elephants thought they were still on land. Two females were led on first.",
        src=["polybius"]),
    obj("raft_elephant", "Elephant on the raft", model="elephant", size=(0.03, 0.026, 0.012), pos=(-0.06, 0.0), elev=0.004, color="#8E8A86", vis={1},
        info="A mahout leads his elephant onto the raft. His words here are imagined.",
        src=["polybius"], speaker="A mahout, elephant driver (imagined)",
        speech={1: "Easy, easy... it's only earth. Follow her. Good girl."}),
    obj("trunk", "A trunk above the water", shape="box", size=(0.0025, 0.012, 0.0025), pos=(-0.06, -0.05), color="#8E8A86", vis={1},
        info="Some elephants panicked and fell into the river. Polybius says they reached the other bank anyway, walking along the bottom with their trunks held above the water to breathe.",
        src=["polybius"]),

    # Scene 3: into the mountains.
    obj("guide", "Gallic mountain guide", model="warrior", size=MAN, pos=(0.025, -0.052), color="#4E6B3A", vis={2},
        info="Local Gauls came with branches as a sign of peace and offered guides. Polybius says Hannibal stayed suspicious - rightly: some of them led the army into an ambush. His words here are imagined.",
        src=["polybius"], speaker="A Gallic mountain guide (imagined)",
        speech={2: "This path is shorter. Trust me."}),
    obj("pass_a", "Col de la Traversette?", shape="sphere", size=(0.008, 0.008, 0.008), pos=(0.05, -0.085), elev=0.034, color="#FFD54A", group="passes", vis={2},
        info="Col de la Traversette, one of the highest candidates. In 2016 scientists reported a layer of churned-up soil and horse dung bacteria dated to about Hannibal's time. A theory, not proof.",
        src=["traversette"]),
    obj("pass_b", "Col du Clapier?", shape="sphere", size=(0.008, 0.008, 0.008), pos=(0.012, -0.125), elev=0.05, color="#FFD54A", group="passes", vis={2},
        info="Col du Clapier: some historians favour it because it fits Polybius' description of a view down onto Italy. Disputed.",
        src=["wiki_crossing"]),
    obj("pass_c", "Mont Cenis?", shape="sphere", size=(0.008, 0.008, 0.008), pos=(0.1, -0.125), elev=0.045, color="#FFD54A", group="passes", vis={2},
        info="Mont Cenis, the Little St Bernard and others have all been suggested. Without a find on the ground, the route stays disputed.",
        src=["wiki_crossing"]),

    # Scene 4: ambush.
    obj("gaul_1", "Mountain tribesman", model="warrior", size=MAN, pos=(0.02, -0.085), elev=0.022, color="#5D7A3A", group="gauls", vis={3},
        info="Mountain tribes attacked the column from the heights above a narrow gorge.", src=["polybius"]),
    obj("gaul_2", "Mountain tribesman", model="warrior", size=MAN, pos=(0.085, -0.08), elev=0.014, color="#5D7A3A", group="gauls", vis={3},
        info="Polybius says the tribesmen were so afraid of the elephants that they kept away from that part of the column.",
        src=["polybius"]),
    obj("rock_1", "Rockfall", shape="sphere", size=(0.007, 0.007, 0.007), pos=(0.03, -0.062), elev=0.004, color="#6E6862", group="rockfall", vis={3},
        info="Rocks rolled down from above. Horses and pack animals fell into the gorge.", src=["polybius"]),
    obj("rock_2", "Rockfall", shape="sphere", size=(0.006, 0.006, 0.006), pos=(0.058, -0.06), elev=0.008, color="#6E6862", group="rockfall", vis={3},
        info="Rocks rolled down from above. Horses and pack animals fell into the gorge.", src=["polybius"]),

    # Scene 5: snow on the pass.
    obj("hannibal_pass", "Hannibal on the pass", model="ancient_rider", size=RIDER, pos=(0.05, -0.088), elev=0.019, color="#6E1E1E", vis={4},
        info="Polybius writes that Hannibal gathered his men at the top and showed them the plains of Italy below. What he said is not recorded word for word; these words are imagined.",
        src=["polybius"], speaker="Hannibal Barca (imagined, after Polybius)",
        speech={4: "Down there is Italy. Down there, the war ends."}),
    obj("elephant_frost", "Elephant in the snow", model="elephant", size=(0.028, 0.025, 0.012), pos=(0.042, -0.072), elev=0.013, color="#B9BDC2", vis={4},
        info="Snow had already fallen on the pass. The elephants were starving: there was almost nothing to eat above the tree line.",
        src=["polybius"]),
    obj("soldier_cold", "Freezing soldier", model="warrior", size=MAN, pos=(0.065, -0.092), elev=0.014, color="#B5651D", vis={4},
        info="Many soldiers came from Africa and Spain and had never seen snow. Men and animals froze to death at night.",
        src=["polybius", "livy"]),

    # Scene 6: the rock.
    obj("landslide", "Landslide", shape="sphere", size=(0.022, 0.018, 0.02), pos=(0.115, -0.04), color="#6E6862", vis={5},
        info="On the way down a landslide had carried the path away. Polybius: the men cut a new track into the slope - one day for horses and mules, three more days before the elephants could pass.",
        src=["polybius"]),
    obj("fire_rock", "Fire and vinegar?", model="fire", size=(0.016, 0.03, 0.016), pos=(0.12, -0.022), color="#5E5650", vis={5},
        info="Livy tells that the soldiers heated the rock with huge fires and poured sour wine on it until it cracked. Polybius does not mention it. It can work on a small scale; on this scale it is doubted.",
        src=["livy", "wiki_crossing"]),

    # Scene 7: Italy.
    obj("roman_scout", "Roman scout", model="ancient_rider", size=RIDER, pos=(0.13, 0.088), color="#A33A2E", vis={6},
        info="Rome had expected to fight Hannibal in Spain. The news that his army stood in northern Italy came as a shock. His words here are imagined.",
        src=["polybius", "britannica"], speaker="A Roman scout (imagined)",
        speech={6: "Elephants. In Italy. Ride to Rome - ride!"}),

    # Scene 8: the Trebia.
    obj("legion_1", "Roman legionaries", model="warrior", size=MAN, pos=(0.0, 0.07), color="#9E2A2B", group="legion", vis={7},
        info="The Roman army under the consul Sempronius. Lured across the freezing river before breakfast, the soldiers were attacked from the front, from the flanks and by an ambush from behind.",
        src=["trebia", "polybius"]),
    obj("legion_2", "Roman legionaries", model="warrior", size=MAN, pos=(0.012, 0.095), color="#9E2A2B", group="legion", vis={7},
        info="Polybius says the Romans waded through the river chest-deep in sleet, already cold and hungry when the battle began.",
        src=["polybius"]),
    obj("legion_3", "Roman legionaries", model="warrior", size=MAN, pos=(0.0, 0.12), color="#9E2A2B", group="legion", vis={7},
        info="Thousands of Romans died at the Trebia. Hannibal's losses were light, but most of his elephants died in the cold weeks that followed.",
        src=["trebia", "polybius"]),
]

moments = [
    dict(date="Spring 218 BC", title="An impossible idea", ambience="day",
         text="Rome rules the sea. Hannibal gathers his army in Spain to march to Italy over land - with 37 elephants.",
         narration="218 BC. Two powers are fighting for control of the Mediterranean: Rome and Carthage, a rich trading city in North Africa. Rome rules the sea. So the young Carthaginian general Hannibal decides to do something nobody expects: he will march an army from Spain over the Pyrenees, across Gaul - today's France - and then over the Alps into Italy. With him come tens of thousands of soldiers, thousands of horses - and 37 war elephants.",
         focus=["hannibal", "carthago_nova", "roman_fleet"], src=["polybius", "britannica"]),
    dict(date="Late summer 218 BC", title="Crossing the Rhône", ambience="day",
         text="Elephants cross the wide river on rafts covered with earth. Some fall in and walk along the bottom.",
         narration="The first great obstacle is the river Rhône. Soldiers and horses cross in boats, but how do you move an elephant over a fast, wide river? The engineers build huge rafts and cover them with earth, so they look like solid ground. Female elephants are led first, and the others follow. Some panic, fall into the water - and simply walk along the river bed, their trunks above the surface like snorkels.",
         focus=["raft", "raft_elephant", "trunk"], src=["polybius"]),
    dict(date="Autumn 218 BC", title="Into the mountains", ambience="dusk",
         text="Narrow, unknown paths. Gallic guides offer help. Which pass Hannibal took is still disputed.",
         narration="It is already autumn when the army reaches the Alps. The paths are narrow, steep and unknown. Local Gallic tribes offer guides - but not all of them can be trusted. Hannibal never wrote down his route, and to this day historians argue which pass he used. Over a dozen candidates have been suggested.",
         focus=["guide", "passes"], src=["polybius", "wiki_crossing", "traversette"]),
    dict(date="Autumn 218 BC", title="Ambush", ambience="fog",
         text="Mountain tribes roll rocks onto the column in a narrow gorge. The attackers avoid the elephants.",
         narration="In a narrow gorge, mountain tribes attack from above, rolling rocks down onto the column. Horses and pack animals fall into the depths. Here, the elephants turn out to be useful in an unexpected way: the attackers are so frightened of these strange giant animals that they avoid them. Hannibal loses many men, but the army pushes through.",
         focus=["gauls", "rockfall", "soldier_1"], src=["polybius"]),
    dict(date="Late autumn 218 BC", title="Snow", ambience="storm",
         text="Snow on the top of the pass. Men and animals starve and freeze. Hannibal points down to Italy.",
         narration="Near the top of the pass, the first snow of the year falls. The soldiers are from Africa and Spain; many have never seen snow before. Food runs short, animals starve, and men freeze to death at night. According to the Greek historian Polybius, Hannibal gathers his soldiers at the top and points down into the valleys of Italy, telling them that they are now climbing over the walls of Rome itself.",
         focus=["hannibal_pass", "elephant_frost", "soldier_cold"], src=["polybius"]),
    dict(date="Late autumn 218 BC", title="The rock", ambience="fog",
         text="A landslide blocks the way down. Livy tells of fire and vinegar; Polybius of days of digging.",
         narration="On the way down, a landslide blocks the path. The Roman historian Livy tells a famous story: Hannibal's men pile up wood, set the rock on fire, then pour sour wine - vinegar - over it until it cracks, and cut a path for the elephants. Is that true? Heating rock and cooling it quickly can crack it, but many historians doubt it worked on this scale. The older account by Polybius only says the men spent days cutting a new path into the slope.",
         focus=["landslide", "fire_rock"], src=["livy", "polybius"]),
    dict(date="Late autumn 218 BC", title="Italy", ambience="day",
         text="About fifteen days after entering the Alps, the army reaches Italy - with about 20,000 foot soldiers and 6,000 cavalry.",
         narration="After about fifteen days in the mountains, the army reaches the plains of northern Italy. But the price is terrible. Polybius writes that Hannibal arrived with only about 20,000 foot soldiers and 6,000 cavalry - a fraction of the army that left Spain months earlier. Most of the losses came from fighting, cold, hunger and desertion along the whole march. Rome cannot believe the news: an enemy army has come over the mountains.",
         focus=["hannibal", "roman_scout", "italy"], src=["polybius"]),
    dict(date="December 218 BC", title="What the elephants did", ambience="storm",
         text="Victory at the Trebia. Then the winter kills almost all the elephants. Hannibal never takes Rome.",
         narration="In December 218 BC, Hannibal defeats a Roman army at the river Trebia, and the elephants help to break the Roman flanks. But the winter is brutal: almost all of them die in the following weeks. Hannibal will stay in Italy for fifteen years and win famous battles like Cannae - but he never takes Rome. In the end, Carthage loses the war. Yet the march over the Alps remains one of the boldest moves in military history.",
         focus=["trebia", "legion", "elephant_1"], src=["trebia", "polybius", "zama"]),
]

sources = [
    dict(id="polybius", title="Polybius, Histories, Book 3", detail="The oldest surviving account of the march (written about 70 years later) - LacusCurtius translation", url="https://penelope.uchicago.edu/Thayer/E/Roman/Texts/Polybius/3*.html", status="established"),
    dict(id="livy", title="Livy, History of Rome, Book 21", detail="Roman account written about 200 years later; tells the fire-and-vinegar story", url="https://en.wikipedia.org/wiki/Ab_Urbe_Condita_Libri", status="disputed"),
    dict(id="wiki_crossing", title="Hannibal's crossing of the Alps", detail="Wikipedia: route, candidate passes, numbers", url="https://en.wikipedia.org/wiki/Hannibal%27s_crossing_of_the_Alps"),
    dict(id="traversette", title="Col de la Traversette", detail="Wikipedia: the pass and the microbial evidence (Mahaney et al., Archaeometry, 2016)", url="https://en.wikipedia.org/wiki/Col_de_la_Traversette", status="theory"),
    dict(id="britannica", title="Hannibal", detail="Encyclopaedia Britannica", url="https://www.britannica.com/biography/Hannibal-Carthaginian-general"),
    dict(id="carthago", title="Carthago Nova", detail="Wikipedia: the Carthaginian base in Spain, today's Cartagena", url="https://en.wikipedia.org/wiki/Carthago_Nova"),
    dict(id="trebia", title="Battle of the Trebia", detail="Wikipedia: December 218 BC", url="https://en.wikipedia.org/wiki/Battle_of_the_Trebia"),
    dict(id="zama", title="Battle of Zama", detail="Wikipedia: 202 BC, the end of the Second Punic War", url="https://en.wikipedia.org/wiki/Battle_of_Zama"),
]

claims = [
    dict(text="Hannibal crossed the Alps in 218 BC, during the Second Punic War.", status="established", sourceIds=["polybius", "livy"]),
    dict(text="He started with 37 elephants.", status="established", sourceIds=["polybius"]),
    dict(text="He arrived in Italy with about 20,000 infantry and 6,000 cavalry (ancient figures, exact numbers uncertain).", status="established", sourceIds=["polybius"]),
    dict(text="We know exactly which pass he used.", status="disputed", sourceIds=["wiki_crossing"]),
    dict(text="Microbial evidence points to the Col de la Traversette.", status="theory", sourceIds=["traversette"]),
    dict(text="The elephants crossed the Rhône on rafts covered with earth.", status="established", sourceIds=["polybius"]),
    dict(text="The rock was split with fire and vinegar.", status="disputed", sourceIds=["livy", "polybius"]),
    dict(text="Almost all elephants died soon after the battle of the Trebia.", status="established", sourceIds=["polybius", "trebia"]),
    dict(text="Hannibal never captured Rome; Carthage lost the war at Zama in 202 BC.", status="established", sourceIds=["zama", "britannica"]),
]

build("hannibal", "Hannibal: Elephants Over the Alps", "Hannibal's march from Spain over the Alps into Italy in 218 BC, with 37 war elephants - from the Rhône to the Trebia.",
      "Hand-written example plan (map-like miniature, distances not to scale; the army travels across the island). People speak imagined lines based on Polybius and Livy. Light and sky are a mood for each moment.",
      "#7E7356", objects, moments, sources, claims)
