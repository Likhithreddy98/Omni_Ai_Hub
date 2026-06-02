const fs = require('fs');
const https = require('https');

function download(url, dest) {
  const options = {
    headers: { 'User-Agent': 'Mozilla/5.0' }
  };
  https.get(url, options, (res) => {
    if (res.statusCode === 200) {
      res.pipe(fs.createWriteStream(dest));
      console.log('Downloaded', dest);
    } else if (res.headers.location) {
        download(res.headers.location, dest);
    } else {
        console.error('Failed', url, res.statusCode);
    }
  }).on('error', (e) => {
    console.error(e);
  });
}

download('https://raw.githubusercontent.com/simple-icons/simple-icons/develop/icons/openai.svg', 'app/src/main/res/drawable/ic_openai.xml');
download('https://raw.githubusercontent.com/simple-icons/simple-icons/develop/icons/googlegemini.svg', 'app/src/main/res/drawable/ic_gemini.xml');
download('https://raw.githubusercontent.com/simple-icons/simple-icons/develop/icons/anthropic.svg', 'app/src/main/res/drawable/ic_claude.xml');
download('https://raw.githubusercontent.com/simple-icons/simple-icons/develop/icons/perplexity.svg', 'app/src/main/res/drawable/ic_perplexity.xml');
