export interface GraphNode { id: string; label: string; category: string | null; degree: number; }
export interface GraphEdge { source: string; target: string; }
export interface Graph { nodes: GraphNode[]; edges: GraphEdge[]; }
