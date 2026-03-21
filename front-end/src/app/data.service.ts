import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../environment/environment.prod';

@Injectable({
  providedIn: 'root'
})
export class DataService {

  constructor(private https:HttpClient) { }
getHelloMessage(): Observable <any> {
  return this.https.get(environment.apiUrl+"/");
}

submitReview(reviewText:string):Observable<any>{
  const payload = {body:reviewText}
  return this.https.post(environment.apiUrl +"/reviews" , payload)
}

}
