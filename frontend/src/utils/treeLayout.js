export const CARD_WIDTH = 200;
export const CARD_HEIGHT = 104;
const SPOUSE_GAP = 28;
const SIBLING_GAP = 48;
const LEVEL_GAP = 165;

/**
 * Computes deterministic generation-layered positions for all people in a tree,
 * placing married couples side-by-side and aligning children neatly beneath parents.
 */
export function computeTreeLayout(people, relationships) {
  if (!people || people.length === 0) {
    return { nodes: [], edges: [], width: 800, height: 500 };
  }

  const personMap = new Map(people.map((p) => [p.id, p]));
  const adj = new Map(people.map((p) => [p.id, []]));

  // Assign generation constraints: rel(a, b) => gen[b] = gen[a] + delta
  for (const r of relationships) {
    if (!personMap.has(r.personAId) || !personMap.has(r.personBId)) continue;
    let delta = 0;
    if (r.relationType === 'PARENT_CHILD' || r.relationType === 'UNCLE_AUNT') delta = 1;
    else if (r.relationType === 'GRANDPARENT_CHILD') delta = 2;
    else delta = 0;

    adj.get(r.personAId).push({ to: r.personBId, delta });
    adj.get(r.personBId).push({ to: r.personAId, delta: -delta });
  }

  // BFS per connected component to compute relative generation numbers
  const gen = new Map();
  const components = [];
  for (const p of people) {
    if (gen.has(p.id)) continue;
    const comp = [];
    const queue = [p.id];
    gen.set(p.id, 0);
    while (queue.length > 0) {
      const curr = queue.shift();
      comp.push(curr);
      const currGen = gen.get(curr);
      for (const edge of adj.get(curr)) {
        if (!gen.has(edge.to)) {
          gen.set(edge.to, currGen + edge.delta);
          queue.push(edge.to);
        }
      }
    }
    // Normalize component so minimum generation is 0
    const minG = Math.min(...comp.map((id) => gen.get(id)));
    for (const id of comp) {
      gen.set(id, gen.get(id) - minG);
    }
    components.push(comp);
  }

  // Group spouses into horizontal pair units within each generation
  const spousePartner = new Map();
  for (const r of relationships) {
    if (r.relationType === 'SPOUSE' && personMap.has(r.personAId) && personMap.has(r.personBId)) {
      if (!spousePartner.has(r.personAId) && !spousePartner.has(r.personBId)) {
        spousePartner.set(r.personAId, r.personBId);
        spousePartner.set(r.personBId, r.personAId);
      }
    }
  }

  // Build parent lookup for horizontal ordering beneath parents
  const parentsOf = new Map();
  for (const r of relationships) {
    if (r.relationType === 'PARENT_CHILD') {
      if (!parentsOf.has(r.personBId)) parentsOf.set(r.personBId, []);
      parentsOf.get(r.personBId).push(r.personAId);
    }
  }

  const positions = new Map();
  let componentOffsetX = 60;

  for (const comp of components) {
    const maxGen = Math.max(...comp.map((id) => gen.get(id)));
    const levelRows = new Map();
    for (let g = 0; g <= maxGen; g++) {
      levelRows.set(g, []);
    }

    const placedInUnit = new Set();
    for (const id of comp) {
      if (placedInUnit.has(id)) continue;
      const g = gen.get(id);
      const partnerId = spousePartner.get(id);
      if (partnerId && comp.includes(partnerId) && gen.get(partnerId) === g && !placedInUnit.has(partnerId)) {
        placedInUnit.add(id);
        placedInUnit.add(partnerId);
        levelRows.get(g).push([id, partnerId]);
      } else {
        placedInUnit.add(id);
        levelRows.get(g).push([id]);
      }
    }

    // Order units top-down using parent average X to minimize crossing lines
    let compMaxWidth = 0;
    const rowWidths = new Map();
    for (let g = 0; g <= maxGen; g++) {
      const units = levelRows.get(g);
      if (g > 0) {
        units.sort((u1, u2) => avgParentX(u1, parentsOf, positions) - avgParentX(u2, parentsOf, positions));
      }
      const totalWidth = units.reduce((acc, u, idx) => {
        const w = u.length === 2 ? CARD_WIDTH * 2 + SPOUSE_GAP : CARD_WIDTH;
        return acc + w + (idx > 0 ? SIBLING_GAP : 0);
      }, 0);
      rowWidths.set(g, totalWidth);
      compMaxWidth = Math.max(compMaxWidth, totalWidth);
    }

    for (let g = 0; g <= maxGen; g++) {
      const units = levelRows.get(g);
      const totalWidth = rowWidths.get(g);
      let cursorX = componentOffsetX + (compMaxWidth - totalWidth) / 2;
      const y = 60 + g * LEVEL_GAP;

      for (const unit of units) {
        if (unit.length === 2) {
          positions.set(unit[0], { x: cursorX, y });
          positions.set(unit[1], { x: cursorX + CARD_WIDTH + SPOUSE_GAP, y });
          cursorX += CARD_WIDTH * 2 + SPOUSE_GAP + SIBLING_GAP;
        } else {
          positions.set(unit[0], { x: cursorX, y });
          cursorX += CARD_WIDTH + SIBLING_GAP;
        }
      }
    }

    componentOffsetX += compMaxWidth + 100;
  }

  const nodes = people.map((p) => ({
    person: p,
    x: positions.get(p.id)?.x ?? 60,
    y: positions.get(p.id)?.y ?? 60
  }));

  const maxX = Math.max(820, ...nodes.map((n) => n.x + CARD_WIDTH + 60));
  const maxY = Math.max(520, ...nodes.map((n) => n.y + CARD_HEIGHT + 80));

  // Build visual edges; merge dual-parent couple edges cleanly from midpoint between spouses
  const edges = buildVisualEdges(relationships, positions, spousePartner);
  return { nodes, edges, width: maxX, height: maxY };
}

function avgParentX(unit, parentsOf, positions) {
  const parentXs = [];
  for (const pid of unit) {
    for (const parentId of parentsOf.get(pid) || []) {
      const pos = positions.get(parentId);
      if (pos) parentXs.push(pos.x + CARD_WIDTH / 2);
    }
  }
  if (parentXs.length === 0) return Number.MAX_SAFE_INTEGER;
  return parentXs.reduce((a, b) => a + b, 0) / parentXs.length;
}

function buildVisualEdges(relationships, positions, spousePartner) {
  const edges = [];
  const childrenByCouple = new Map();
  const singleParentChildren = [];

  // Map spouse links
  for (const r of relationships) {
    const pA = positions.get(r.personAId);
    const pB = positions.get(r.personBId);
    if (!pA || !pB) continue;

    if (r.relationType === 'SPOUSE') {
      const left = pA.x <= pB.x ? pA : pB;
      const right = pA.x <= pB.x ? pB : pA;
      edges.push({
        id: `spouse-${r.id}`,
        relId: r.id,
        kind: 'SPOUSE',
        x1: left.x + CARD_WIDTH,
        y1: left.y + CARD_HEIGHT / 2,
        x2: right.x,
        y2: right.y + CARD_HEIGHT / 2
      });
    } else if (r.relationType === 'SIBLING' || r.relationType === 'COUSIN') {
      edges.push({
        id: `${r.relationType.toLowerCase()}-${r.id}`,
        relId: r.id,
        kind: r.relationType,
        x1: pA.x + CARD_WIDTH / 2,
        y1: pA.y + CARD_HEIGHT / 2,
        x2: pB.x + CARD_WIDTH / 2,
        y2: pB.y + CARD_HEIGHT / 2
      });
    } else if (r.relationType === 'GRANDPARENT_CHILD' || r.relationType === 'UNCLE_AUNT') {
      edges.push({
        id: `${r.relationType.toLowerCase()}-${r.id}`,
        relId: r.id,
        kind: r.relationType,
        x1: pA.x + CARD_WIDTH / 2,
        y1: pA.y + CARD_HEIGHT,
        x2: pB.x + CARD_WIDTH / 2,
        y2: pB.y
      });
    }
  }

  // Group PARENT_CHILD by child to see if both parents are married couple
  const parentsOfChild = new Map();
  for (const r of relationships) {
    if (r.relationType === 'PARENT_CHILD') {
      if (!parentsOfChild.has(r.personBId)) parentsOfChild.set(r.personBId, []);
      parentsOfChild.get(r.personBId).push(r);
    }
  }

  for (const [childId, parentRels] of parentsOfChild.entries()) {
    const childPos = positions.get(childId);
    if (!childPos) continue;

    if (parentRels.length === 2) {
      const id1 = parentRels[0].personAId;
      const id2 = parentRels[1].personAId;
      if (spousePartner.get(id1) === id2) {
        const key = `${Math.min(id1, id2)}-${Math.max(id1, id2)}`;
        if (!childrenByCouple.has(key)) {
          childrenByCouple.set(key, { p1: id1, p2: id2, children: [] });
        }
        childrenByCouple.get(key).children.push({ childId, relId: parentRels[0].id });
        continue;
      }
    }

    for (const pr of parentRels) {
      singleParentChildren.push(pr);
    }
  }

  for (const [key, group] of childrenByCouple.entries()) {
    const pos1 = positions.get(group.p1);
    const pos2 = positions.get(group.p2);
    if (!pos1 || !pos2) continue;
    const left = pos1.x <= pos2.x ? pos1 : pos2;
    const right = pos1.x <= pos2.x ? pos2 : pos1;
    const originX = (left.x + CARD_WIDTH + right.x) / 2;
    const originY = left.y + CARD_HEIGHT / 2;

    for (const ch of group.children) {
      const childPos = positions.get(ch.childId);
      if (!childPos) continue;
      edges.push({
        id: `pc-couple-${key}-${ch.childId}`,
        relId: ch.relId,
        kind: 'PARENT_CHILD',
        x1: originX,
        y1: originY,
        x2: childPos.x + CARD_WIDTH / 2,
        y2: childPos.y
      });
    }
  }

  for (const pr of singleParentChildren) {
    const pPos = positions.get(pr.personAId);
    const cPos = positions.get(pr.personBId);
    if (!pPos || !cPos) continue;
    edges.push({
      id: `pc-single-${pr.id}`,
      relId: pr.id,
      kind: 'PARENT_CHILD',
      x1: pPos.x + CARD_WIDTH / 2,
      y1: pPos.y + CARD_HEIGHT,
      x2: cPos.x + CARD_WIDTH / 2,
      y2: cPos.y
    });
  }

  return edges;
}

/**
 * Computes human-readable relation labels (keys matching i18n `relations.*`)
 * from the selected anchor person to every other person in the tree.
 */
export function computeRelationsFrom(anchorId, people, relationships) {
  const result = new Map();
  if (!anchorId || !people || people.length === 0) return result;

  const personMap = new Map(people.map((p) => [p.id, p]));
  if (!personMap.has(anchorId)) return result;

  result.set(anchorId, 'SELF');

  const parents = new Map();
  const children = new Map();
  const spouses = new Map();
  const explicitSiblings = new Map();
  const grandparents = new Map();
  const grandchildren = new Map();
  const unclesAunts = new Map();
  const niecesNephews = new Map();
  const cousins = new Map();

  const add = (m, k, v) => {
    if (!m.has(k)) m.set(k, new Set());
    m.get(k).add(v);
  };

  for (const r of relationships) {
    if (r.relationType === 'PARENT_CHILD') {
      add(parents, r.personBId, r.personAId);
      add(children, r.personAId, r.personBId);
    } else if (r.relationType === 'SPOUSE') {
      add(spouses, r.personAId, r.personBId);
      add(spouses, r.personBId, r.personAId);
    } else if (r.relationType === 'SIBLING') {
      add(explicitSiblings, r.personAId, r.personBId);
      add(explicitSiblings, r.personBId, r.personAId);
    } else if (r.relationType === 'GRANDPARENT_CHILD') {
      add(grandparents, r.personBId, r.personAId);
      add(grandchildren, r.personAId, r.personBId);
    } else if (r.relationType === 'UNCLE_AUNT') {
      add(unclesAunts, r.personBId, r.personAId);
      add(niecesNephews, r.personAId, r.personBId);
    } else if (r.relationType === 'COUSIN') {
      add(cousins, r.personAId, r.personBId);
      add(cousins, r.personBId, r.personAId);
    }
  }

  const getSiblingsOf = (pid) => {
    const sibs = new Set(explicitSiblings.get(pid) || []);
    for (const par of parents.get(pid) || []) {
      for (const ch of children.get(par) || []) {
        if (ch !== pid) sibs.add(ch);
      }
    }
    return sibs;
  };

  const assign = (pid, maleKey, femaleKey, fallbackKey) => {
    if (result.has(pid)) return;
    const g = personMap.get(pid)?.gender;
    if (g === 'MALE') result.set(pid, maleKey);
    else if (g === 'FEMALE') result.set(pid, femaleKey);
    else result.set(pid, fallbackKey);
  };

  // Immediate relations
  for (const s of spouses.get(anchorId) || []) assign(s, 'SPOUSE', 'SPOUSE', 'SPOUSE');
  for (const p of parents.get(anchorId) || []) assign(p, 'FATHER', 'MOTHER', 'FATHER');
  for (const c of children.get(anchorId) || []) assign(c, 'SON', 'DAUGHTER', 'SON');

  const mySibs = getSiblingsOf(anchorId);
  for (const sib of mySibs) assign(sib, 'BROTHER', 'SISTER', 'BROTHER');

  // Grandparents (via parents or direct)
  for (const p of parents.get(anchorId) || []) {
    for (const gp of parents.get(p) || []) assign(gp, 'GRANDFATHER', 'GRANDMOTHER', 'GRANDFATHER');
    for (const ua of getSiblingsOf(p)) assign(ua, 'UNCLE', 'AUNT', 'UNCLE');
  }
  for (const gp of grandparents.get(anchorId) || []) assign(gp, 'GRANDFATHER', 'GRANDMOTHER', 'GRANDFATHER');
  for (const ua of unclesAunts.get(anchorId) || []) assign(ua, 'UNCLE', 'AUNT', 'UNCLE');

  // Spouses of uncles/aunts
  for (const [pid, label] of Array.from(result.entries())) {
    if (label === 'UNCLE' || label === 'AUNT') {
      for (const sp of spouses.get(pid) || []) assign(sp, 'UNCLE', 'AUNT', 'UNCLE');
      for (const cous of children.get(pid) || []) assign(cous, 'COUSIN', 'COUSIN', 'COUSIN');
    }
  }
  for (const cous of cousins.get(anchorId) || []) assign(cous, 'COUSIN', 'COUSIN', 'COUSIN');

  // Grandchildren & Nephews/Nieces
  for (const c of children.get(anchorId) || []) {
    for (const gc of children.get(c) || []) assign(gc, 'GRANDSON', 'GRANDDAUGHTER', 'GRANDSON');
  }
  for (const gc of grandchildren.get(anchorId) || []) assign(gc, 'GRANDSON', 'GRANDDAUGHTER', 'GRANDSON');

  for (const sib of mySibs) {
    for (const np of children.get(sib) || []) assign(np, 'NEPHEW', 'NIECE', 'NEPHEW');
  }
  for (const np of niecesNephews.get(anchorId) || []) assign(np, 'NEPHEW', 'NIECE', 'NEPHEW');

  return result;
}
