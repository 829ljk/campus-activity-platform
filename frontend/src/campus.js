export const campuses = ['普陀', '闵行', '临港']
export const campusLabel = a => a.campus ? a.campus + '校区' : '校区待确认'
export function venue(a) {
  const place = a.location?.replace(/^(普陀|中北|闵行|临港)校区[ ·，、-]*/, '') || ''
  return [campusLabel(a), place].filter(Boolean).join(' · ')
}
export const matchesCampus = (a, campus) => !campus || (a.campus || 'unknown') === campus
