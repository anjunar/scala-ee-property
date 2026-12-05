#!/bin/sh
# Spike E-P53: the size of the metamodels that section 23 replaces, counted in the application that uses them
# (anjunar-stack, read only). Counts of source lines that match; a line with two matches counts once.
# Run from Git Bash:  sh spikes/metamodel-inventory/count.sh /c/Users/Patrick/IdeaProjects/anjunar/anjunar-stack
stack="$1"
cd "$stack" || exit 1
echo "anjunar-stack at $(git log --oneline -1 | cut -c1-8) (Scala sources, main and test)"
count() { printf '%5s  %s\n' "$(grep -rhE --include=*.scala "$2" . | wc -l)" "$1"; }
count "schema classes, one per entity or DTO (class Schema extends ...Schema[...])"   'class Schema extends [A-Za-z]*Schema\['
count "property declarations in them (= property(_.member ...))"                      '= property\(_\.'
count "  of which name a visibility rule class (= property(_.member, classOf[...]))"  '= property\(_\.[A-Za-z0-9_]+, classOf\['
count "visibility rule classes (extends ...Rule[...])"                                'extends [A-Za-z]*Rule\['
count "criteria selections through a schema property (.get(X.schema.member))"        '\.get\([A-Z][A-Za-z]*\.schema\.[a-zA-Z]+\)'
count "criteria selections through a schema property's name (X.schema.member.name)"   '\.schema\.[a-zA-Z]+\.name\)'
count "criteria selections by a string literal on a root, join or path (.get(\"m\"))"  '(root|join|Root|Join|path|Path)[A-Za-z0-9_.()\[\]]*\.get(\[[A-Za-z.]+\])?\("[a-zA-Z]+"\)'
count "queries created (createQuery(), all kinds, including mocks in tests)"          'createQuery\('
count "  of which take a JPQL string literal on the same line (createQuery(\"...)"     'createQuery\((s?"|""")'
# Added after the independent review of section 23 (F17, F7, F8): every declaration method of the schemas, and the
# application's search framework and selections by string (E-P59).
echo "schema member declarations by method, and those that name a rule class (classOf[...] in the same call)"
count "  = property(_.member ...)"                     '= property\(_\.'
count "  = reference(_.member ...)"                    '= reference\(_\.'
count "  = list(_.member ...)"                         '= list\(_\.'
count "  = set(_.member ...)"                          '= set\(_\.'
count "  = property(_.member ..., classOf[...])"       '= property\(_\.[^)]*classOf\['
count "  = reference(_.member ..., classOf[...])"      '= reference\(_\.[^)]*classOf\['
count "  = list(_.member ..., classOf[...])"           '= list\(_\.[^)]*classOf\['
count "  = set(_.member ..., classOf[...])"            '= set\(_\.[^)]*classOf\['
echo "the search framework (search beans, predicate and sort providers)"
count "  predicate providers (extends ...PredicateProvider[...])"   'extends [A-Za-z]*PredicateProvider\['
count "  sort providers (extends SortProvider[...])"                'extends SortProvider\['
count "  fields annotated @RestPredicate"                           '@RestPredicate'
count "  fields annotated @RestSort"                                '@RestSort'
echo "selections by string and subqueries"
count "  .query(\"member\" -> ...) and .queryAll(\"member\" -> ...)"  '\.(query|queryAll)\(\s*"[a-zA-Z.]+"\s*->'
count "  root.get[T](\"member\")"                                   'root\.get\[[^]]*\]\("[a-zA-Z.]+"\)'
count "  criteria subqueries (.subquery()"                          '\.subquery\('
