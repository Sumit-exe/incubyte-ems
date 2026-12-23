/** Shown in the footer. A link without an address is left out. */
export const AUTHOR = 'Sumit Sharma'

const REPOSITORY = 'https://github.com/Sumit-exe/incubyte-ems'

export const LINKS = [
  { label: 'LinkedIn', href: '' },
  { label: 'GitHub project', href: REPOSITORY },
  { label: 'Documentation and setup', href: `${REPOSITORY}#readme` },
].filter((link) => link.href)
