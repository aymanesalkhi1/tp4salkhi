1. La question sur le fine-tuning ne retrouvait pas le bon extrait

Question posée : dans le chat, après une question sur le RAG, la question
« Et le fine-tuning, quelle est la différence ? » a reçu la réponse
« Les extraits fournis ne contiennent pas d'explication sur la différence
avec le fine-tuning. »
Le fichier rag.pdf contient pourtant le cours sur le fine-tuning.

Réponse reçue : le récupérateur ne gardait que 2 extraits, avec un score
minimum de 0,5. La question reformulée restait proche du RAG, donc les deux
extraits retenus parlaient du RAG et le passage sur le fine-tuning était écarté.
Il fallait élargir la recherche dans ServiceRag : maxResults à 4 et minScore
à 0,3. La même question retrouve alors le fine-tuning, et une question sur
JSF continue d'être routée vers jsf.pdf.

Ce que j'ai appris : un seuil trop haut ou trop peu d'extraits peut faire
répondre le modèle qu'il n'a pas l'information, alors que le document est
bien indexé.