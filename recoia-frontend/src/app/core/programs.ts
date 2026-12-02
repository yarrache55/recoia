/**
 * Study programs of the university, grouped by department.
 * The saved value is the full text ("Computer Science · Licence 3 · ISI"):
 * the AI reads it as part of the student's profile, so the department name helps it.
 */
export interface ProgramGroup {
  department: string;
  programs: string[];
}

export const PROGRAM_GROUPS: ProgramGroup[] = [
  {
    department: 'Computer Science',
    programs: [
      'Licence 1', 'Licence 2',
      'Licence 3 · Ingénierie des Systèmes d’Information', 'Licence 3 · Systèmes d’Information',
      'Master 1 · Ingénieurie des Systèmes Intelligents Informatiques', 'Master 1 · Réseaux et Systèmes Embarqués', 'Master 1 · Analyse et Sciences de Données',
      'Master 2 · Ingénieurie des Systèmes Intelligents Informatiques', 'Master 2 · Réseaux et Systèmes Embarqués', 'Master 2 · Analyse et Sciences de Données'
    ]
  },
  {
    department: 'Mathematics',
    programs: [
      'Licence 1',
      'Licence 2 · Mathématiques appliquées', 'Licence 2 · Mathématiques',
      'Licence 3',
      'Master 1 · Analyse et sciences des données', 'Master 1· Recherche opérationnelle',
      'Master 2 · Analyse et sciences des données', 'Master 2 · Recherche opérationnelle'
    ]
  },
  {
    department: 'Sciences de la matière',
    programs: [
      'Licence 1',
      'Licence 2 · Physique', 'Licence 2 · Chimie',
      'Licence 3 · Chimie analytique', 'Licence 3 · Chimie pharmaceutique',
      'Licence 3 · Physique fondamentale', 'Licence 3 · Physique énergétique',
      'Master 1', 'Master 2'
    ]
  },
  {
    department: 'Architecture',
    programs: ['Licence 1', 'Licence 2', 'Licence 3', 'Master 1', 'Master 2']
  },
  {
    department: 'Biology',
    programs: [
      'Licence 1',
      'Licence 2 · Sciences biologiques', 'Licence 2 · Biotechnologies',
      'Licence 2 · Sciences alimentaires', 'Licence 2 · Écologie et environnement',
      'Licence 3 · Biochimie', 'Licence 3 · Microbiologie',
      'Master 1', 'Master 2'
    ]
  }
];

/** "Computer Science" + "Licence 3 · ISI" -> "Computer Science · Licence 3 · ISI" (the saved value). */
export function programValue(department: string, program: string): string {
  return `${department} · ${program}`;
}

/** Every program as one flat list of saved values. */
export const PROGRAMS: string[] = PROGRAM_GROUPS.flatMap(g => g.programs.map(p => programValue(g.department, p)));