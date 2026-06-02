const fs = require('fs');
const https = require('https');

function download(url, dest) {
  const options = {
    headers: { 'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)' }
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

download('https://upload.wikimedia.org/wikipedia/commons/thumb/0/04/ChatGPT_logo.svg/512px-ChatGPT_logo.svg.png', 'app/src/main/res/drawable/ic_openai.png');
download('https://upload.wikimedia.org/wikipedia/commons/thumb/8/8a/Google_Gemini_logo.svg/512px-Google_Gemini_logo.svg.png', 'app/src/main/res/drawable/ic_gemini.png');
download('https://upload.wikimedia.org/wikipedia/commons/thumb/d/d7/Claude_AI_logo.svg/512px-Claude_AI_logo.svg.png', 'app/src/main/res/drawable/ic_claude.png');
download('https://upload.wikimedia.org/wikipedia/commons/thumb/1/1d/Perplexity_AI_logo.svg/512px-Perplexity_AI_logo.svg.png', 'app/src/main/res/drawable/ic_perplexity.png');
