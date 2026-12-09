#replace the TOKEN value with your API KEY
curl --request 'POST' \
      --url 'https://data.decodo.com/v1/crawl' \
      --header 'Accept: application/json' \
      --header 'Authorization: Bearer TOKEN VALUE' \
      --header 'Content-Type: application/json' \
      --data '
    {
    "url": "https://decodo.com",
    "limit": 2,
    "max_depth": 1,
    "sitemap": "skip"
    }
'
